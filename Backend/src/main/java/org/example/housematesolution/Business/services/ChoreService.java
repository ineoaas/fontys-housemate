package org.example.housematesolution.Business.services;

import jakarta.transaction.Transactional;
import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.ChorePeriod;
import org.example.housematesolution.Business.domain.ChoreSwap;
import org.example.housematesolution.Business.domain.ChoreTurn;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.HousemateCredits;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.rotation.Assignment;
import org.example.housematesolution.Business.domain.rotation.AssignmentReason;
import org.example.housematesolution.Business.domain.rotation.LeastCountPerChoreRule;
import org.example.housematesolution.Business.exceptions.ChoreAlreadyDoneException;
import org.example.housematesolution.Business.exceptions.ChoreAlreadyExistsException;
import org.example.housematesolution.Business.exceptions.ChoreNotFoundException;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.exceptions.HousemateNotFoundException;
import org.example.housematesolution.Business.exceptions.NoSwapCandidateException;
import org.example.housematesolution.Business.exceptions.NotChoreAssigneeException;
import org.example.housematesolution.Business.repositories.ChoreRepository;
import org.example.housematesolution.Business.repositories.HouseRepository;
import org.example.housematesolution.Business.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ChoreService {

    private final ChoreRepository choreRepository;
    private final HouseRepository houseRepository;
    private final UserRepository userRepository;
    // Injected instead of calling LocalDateTime.now(), so tests can fix the time
    private final Clock clock;
    // Variant B: whoever has done this chore the fewest times. Typed as the class, not the
    // ChoreRotationRule interface, because only B can explain its choice.
    private final LeastCountPerChoreRule rotationRule = new LeastCountPerChoreRule();

    public ChoreService(ChoreRepository choreRepository, HouseRepository houseRepository,
                        UserRepository userRepository, Clock clock) {
        this.choreRepository = choreRepository;
        this.houseRepository = houseRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public Chore createChore(String choreName, int intervalDays, int effort, UUID houseId ) {

        String cleanedName = choreName.trim().toLowerCase();
        // Check if house exists
        House house = houseRepository.findById(houseId)
                .orElseThrow(() -> new HouseNotFoundException(houseId));

        // Check if chore already exists
        if (choreRepository.existsByHouseIdAndName(houseId, cleanedName)) {
            throw new ChoreAlreadyExistsException(cleanedName);
        }

        Chore chore = new Chore(null, cleanedName, intervalDays, effort, LocalDateTime.now(clock), house);
        return choreRepository.save(chore);
    }

    public List<Chore> getChores(UUID houseId) {
        if (!houseRepository.existsById(houseId)) {
            throw new HouseNotFoundException(houseId);
        }
        return choreRepository.findByHouseId(houseId);
    }

    // Who does the chore this period, worked out from the completion log, so the turn is never stored
    public User assignChore(UUID houseId, UUID choreId) {
        return getTurn(houseId, choreId).assignee();
    }

    // The chore's current period: who has it and why, whether it is done, and whether the last period was missed
    public ChoreTurn getTurn(UUID houseId, UUID choreId) {
        return currentTurn(findChoreInHouse(houseId, choreId), LocalDateTime.now(clock));
    }

    // Logs who actually did the chore. It counts for doneBy, so covering for the assignee earns the credit
    // and the assignee stays first in line for the next period.
    @Transactional
    public ChoreCompletion completeChore(UUID houseId, UUID choreId, UUID doneById) {
        Chore chore = findChoreInHouse(houseId, choreId);
        User doneBy = findCurrentMember(houseId, doneById);
        LocalDateTime now = LocalDateTime.now(clock);

        ChoreTurn turn = currentTurn(chore, now);
        if (turn.isDone()) {
            throw new ChoreAlreadyDoneException(chore.getName(), turn.period().dueAt());
        }

        ChoreCompletion completion = new ChoreCompletion(null, now, chore, chore.getHouse(), turn.assignee(), doneBy);
        return choreRepository.saveCompletion(completion);
    }

    // The assignee can't do it this period, so the next housemate in line gets it.
    // Nothing goes in the completion log, so nobody's count changes.
    @Transactional
    public User requestSwap(UUID houseId, UUID choreId, UUID requestedById) {
        Chore chore = findChoreInHouse(houseId, choreId);
        LocalDateTime now = LocalDateTime.now(clock);

        ChoreTurn turn = currentTurn(chore, now);
        if (turn.isDone()) {
            throw new ChoreAlreadyDoneException(chore.getName(), turn.period().dueAt());
        }
        if (!turn.assignee().getId().equals(requestedById)) {
            throw new NotChoreAssigneeException(chore.getName());
        }
        if (turn.assignment().reason() == AssignmentReason.ONLY_CANDIDATE) {
            throw new NoSwapCandidateException(chore.getName());
        }

        choreRepository.saveSwap(new ChoreSwap(null, chore, turn.assignee(), turn.period().start(), now));
        return currentTurn(chore, now).assignee();
    }

    // Credits of every current housemate this month, in the order the repository lists them.
    // Credits start again at 0 on the 1st; the rotation still uses the whole completion log.
    public List<HousemateCredits> getCredits(UUID houseId) {
        if (!houseRepository.existsById(houseId)) {
            throw new HouseNotFoundException(houseId);
        }
        LocalDateTime monthStart = LocalDate.now(clock).withDayOfMonth(1).atStartOfDay();
        List<ChoreCompletion> thisMonth = choreRepository.findCompletionsByHouseId(houseId).stream()
                .filter(completion -> !completion.getCompletedAt().isBefore(monthStart))
                .toList();

        return currentMembers(houseId).stream()
                .map(member -> new HousemateCredits(member, thisMonth.stream()
                        .filter(completion -> completion.getDoneBy().getId().equals(member.getId()))
                        .count()))
                .toList();
    }

    // Completed chores of the house, newest first. Both filters are optional and can be combined.
    public List<ChoreCompletion> getChoreHistory(UUID houseId, UUID choreId, UUID doneById) {
        if (!houseRepository.existsById(houseId)) {
            throw new HouseNotFoundException(houseId);
        }
        // The query always limits to this house, so another house's chore or housemate id just finds nothing
        return choreRepository.findCompletionHistory(houseId, choreId, doneById);
    }

    private ChoreTurn currentTurn(Chore chore, LocalDateTime now) {
        UUID houseId = chore.getHouse().getId();
        ChorePeriod period = ChorePeriod.current(chore, now);

        Set<UUID> swappedAway = choreRepository.findSwaps(chore.getId(), period.start()).stream()
                .map(swap -> swap.getRequestedBy().getId())
                .collect(Collectors.toSet());
        List<User> candidates = currentMembers(houseId).stream()
                .filter(member -> !swappedAway.contains(member.getId()))
                .toList();
        // All of the house's completions, because ties are broken on completions across all chores
        List<ChoreCompletion> completions = choreRepository.findCompletionsByHouseId(houseId);

        Assignment assignment = rotationRule.assign(candidates, chore, completions);
        // ONLY_CANDIDATE stays, because it tells requestSwap there is nobody left to pass the chore to
        if (!swappedAway.isEmpty() && assignment.reason() != AssignmentReason.ONLY_CANDIDATE) {
            assignment = assignment.withReason(AssignmentReason.SWAPPED_IN);
        }

        ChoreTurn.Status status = isDoneIn(period, chore, completions) ? ChoreTurn.Status.DONE : ChoreTurn.Status.OPEN;
        // The first period has nothing before it, so it can't have been missed
        ChorePeriod previous = period.previous();
        boolean previousPeriodMissed = !previous.start().isBefore(chore.getCreatedAt())
                && !isDoneIn(previous, chore, completions);

        return new ChoreTurn(chore, period, assignment, status, previousPeriodMissed);
    }

    private static boolean isDoneIn(ChorePeriod period, Chore chore, List<ChoreCompletion> completions) {
        return completions.stream()
                .filter(completion -> completion.getChore().getId().equals(chore.getId()))
                .anyMatch(completion -> period.contains(completion.getCompletedAt()));
    }

    // A chore of another house counts as not found, so houses can't see each other's chores
    private Chore findChoreInHouse(UUID houseId, UUID choreId) {
        return choreRepository.findById(choreId)
                .filter(found -> found.getHouse().getId().equals(houseId))
                .orElseThrow(() -> new ChoreNotFoundException(choreId));
    }

    // Looked up within the house, so a user of another house counts as not found
    private User findCurrentMember(UUID houseId, UUID userId) {
        return currentMembers(houseId).stream()
                .filter(member -> member.getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new HousemateNotFoundException(userId));
    }

    private List<User> currentMembers(UUID houseId) {
        return userRepository.findByHouseId(houseId).stream()
                .filter(member -> member.getMovedOutAt() == null)
                .toList();
    }
}
