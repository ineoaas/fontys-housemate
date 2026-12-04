package org.example.housematesolution.Business.services;

import jakarta.transaction.Transactional;
import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.rotation.ChoreRotationRule;
import org.example.housematesolution.Business.domain.rotation.LeastCountPerChoreRule;
import org.example.housematesolution.Business.exceptions.ChoreAlreadyExistsException;
import org.example.housematesolution.Business.exceptions.ChoreNotFoundException;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.repositories.ChoreRepository;
import org.example.housematesolution.Business.repositories.HouseRepository;
import org.example.housematesolution.Business.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ChoreService {

    private final ChoreRepository choreRepository;
    private final HouseRepository houseRepository;
    private final UserRepository userRepository;
    // Injected instead of calling LocalDateTime.now(), so tests can fix the time
    private final Clock clock;
    // Variant B: whoever has done this chore the fewest times
    private final ChoreRotationRule rotationRule = new LeastCountPerChoreRule();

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
    // Works out who does the chore next from the completion log, so the turn is never stored a chore of another house counts as not found, so houses can't see each other's chores
    public User assignChore(UUID houseId, UUID choreId) {
        Chore chore = choreRepository.findById(choreId)
                .filter(found -> found.getHouse().getId().equals(houseId))
                .orElseThrow(() -> new ChoreNotFoundException(choreId));

        List<User> currentMembers = userRepository.findByHouseId(houseId).stream()
                .filter(member -> member.getMovedOutAt() == null)
                .toList();
        // All of the house's completions, because ties are broken on completions across all chores
        List<ChoreCompletion> completions = choreRepository.findCompletionsByHouseId(houseId);

        return rotationRule.nextAssignee(currentMembers, chore, completions);
    }
}
