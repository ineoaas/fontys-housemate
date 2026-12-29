package org.example.housematesolution.unit.Business.services;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.ChoreSwap;
import org.example.housematesolution.Business.domain.ChoreTurn;
import org.example.housematesolution.Business.domain.HousemateCredits;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.rotation.AssignmentReason;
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
import org.example.housematesolution.Business.services.ChoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChoreServiceTests {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 2, 9, 0);

    private ChoreRepository choreRepository;
    private HouseRepository houseRepository;
    private UserRepository userRepository;
    private ChoreService choreService;

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");

    @BeforeEach
    void setUp() {
        // Repositories are mocked at the Business layer boundary, so no database is needed
        choreRepository = mock(ChoreRepository.class);
        houseRepository = mock(HouseRepository.class);
        userRepository = mock(UserRepository.class);
        Clock fixedClock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        choreService = new ChoreService(choreRepository, houseRepository, userRepository, fixedClock);
    }

    private Chore savedChore() {
        ArgumentCaptor<Chore> captor = ArgumentCaptor.forClass(Chore.class);
        verify(choreRepository).save(captor.capture());
        return captor.getValue();
    }

    // ---------- createChore ----------

    @Test
    void createChore_validInput_savesChoreInThatHouse() {
        when(houseRepository.findById(house.getId())).thenReturn(Optional.of(house));
        when(choreRepository.save(any(Chore.class))).thenAnswer(call -> call.getArgument(0));

        choreService.createChore("dishes", 1, 2, house.getId());

        Chore saved = savedChore();
        assertThat(saved.getName()).isEqualTo("dishes");
        assertThat(saved.getIntervalDays()).isEqualTo(1);
        assertThat(saved.getEffort()).isEqualTo(2);
        assertThat(saved.getHouse().getId()).isEqualTo(house.getId());
    }

    @Test
    void createChore_validInput_returnsChoreAsSavedByRepository() {
        Chore stored = new Chore(UUID.randomUUID(), "dishes", 1, 2, NOW, house);
        when(houseRepository.findById(house.getId())).thenReturn(Optional.of(house));
        when(choreRepository.save(any(Chore.class))).thenReturn(stored);

        Chore result = choreService.createChore("dishes", 1, 2, house.getId());

        assertThat(result).isSameAs(stored);
    }

    @Test
    void createChore_validInput_setsCreatedAtToNow() {
        when(houseRepository.findById(house.getId())).thenReturn(Optional.of(house));
        when(choreRepository.save(any(Chore.class))).thenAnswer(call -> call.getArgument(0));

        choreService.createChore("dishes", 1, 2, house.getId());

        assertThat(savedChore().getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void createChore_nameWithSpacesAndCapitals_savesTrimmedLowercaseName() {
        when(houseRepository.findById(house.getId())).thenReturn(Optional.of(house));
        when(choreRepository.save(any(Chore.class))).thenAnswer(call -> call.getArgument(0));

        choreService.createChore("  Take Out Trash ", 7, 1, house.getId());

        assertThat(savedChore().getName()).isEqualTo("take out trash");
    }

    @Test
    void createChore_houseDoesNotExist_throwsAndSavesNothing() {
        when(houseRepository.findById(house.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> choreService.createChore("dishes", 1, 2, house.getId()))
                .isInstanceOf(HouseNotFoundException.class);

        verify(choreRepository, never()).save(any(Chore.class));
    }

    @Test
    void createChore_sameNameWithOtherCaseAndSpaces_throwsAndSavesNothing() {
        when(houseRepository.findById(house.getId())).thenReturn(Optional.of(house));
        when(choreRepository.existsByHouseIdAndName(house.getId(), "dishes")).thenReturn(true);

        assertThatThrownBy(() -> choreService.createChore(" Dishes ", 1, 2, house.getId()))
                .isInstanceOf(ChoreAlreadyExistsException.class);

        verify(choreRepository, never()).save(any(Chore.class));
    }

    // ---------- getChores ----------

    @Test
    void getChores_houseExists_returnsChoresOfThatHouse() {
        List<Chore> chores = List.of(new Chore(UUID.randomUUID(), "dishes", 1, 2, NOW, house));
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        when(choreRepository.findByHouseId(house.getId())).thenReturn(chores);

        List<Chore> result = choreService.getChores(house.getId());

        assertThat(result).isEqualTo(chores);
    }

    @Test
    void getChores_houseDoesNotExist_throwsWithoutQueryingChores() {
        when(houseRepository.existsById(house.getId())).thenReturn(false);

        assertThatThrownBy(() -> choreService.getChores(house.getId()))
                .isInstanceOf(HouseNotFoundException.class);

        verify(choreRepository, never()).findByHouseId(any(UUID.class));
    }

    // ---------- assignChore ----------

    private User member(String name, LocalDateTime joinedAt, LocalDateTime movedOutAt) {
        return new User(UUID.randomUUID(), name, name.toLowerCase() + "@example.com", house, joinedAt, movedOutAt);
    }

    private Chore storedChore(House owner) {
        Chore chore = new Chore(UUID.randomUUID(), "dishes", 1, 2, NOW, owner);
        when(choreRepository.findById(chore.getId())).thenReturn(Optional.of(chore));
        return chore;
    }

    @Test
    void assignChore_noCompletions_returnsEarliestJoiner() {
        Chore chore = storedChore(house);
        User anna = member("Anna", NOW.minusDays(10), null);
        User ben = member("Ben", NOW.minusDays(5), null);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(ben, anna));
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of());

        User assignee = choreService.assignChore(house.getId(), chore.getId());

        assertThat(assignee.getId()).isEqualTo(anna.getId());
    }

    @Test
    void assignChore_earliestJoinerDidItAlready_returnsOtherMember() {
        Chore chore = storedChore(house);
        User anna = member("Anna", NOW.minusDays(10), null);
        User ben = member("Ben", NOW.minusDays(5), null);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(anna, ben));
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of(
                new ChoreCompletion(UUID.randomUUID(), NOW.minusDays(1), chore, house, anna, anna)));

        User assignee = choreService.assignChore(house.getId(), chore.getId());

        assertThat(assignee.getId()).isEqualTo(ben.getId());
    }

    @Test
    void assignChore_movedOutMember_isSkipped() {
        Chore chore = storedChore(house);
        User movedOut = member("Anna", NOW.minusDays(10), NOW.minusDays(1));
        User ben = member("Ben", NOW.minusDays(5), null);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(movedOut, ben));
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of());

        User assignee = choreService.assignChore(house.getId(), chore.getId());

        assertThat(assignee.getId()).isEqualTo(ben.getId());
    }

    @Test
    void assignChore_memberWithoutJoinedAt_returnsAMember() {
        Chore chore = storedChore(house);
        User legacy = member("Legacy", null, null);
        User ben = member("Ben", NOW.minusDays(5), null);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(ben, legacy));
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of());

        User assignee = choreService.assignChore(house.getId(), chore.getId());

        assertThat(assignee.getId()).isEqualTo(legacy.getId());
    }

    // Smallest house: one member is the only possible answer
    @Test
    void assignChore_singleMember_returnsThatMember() {
        Chore chore = storedChore(house);
        User anna = member("Anna", NOW.minusDays(10), null);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(anna));
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of(
                new ChoreCompletion(UUID.randomUUID(), NOW.minusDays(1), chore, house, anna, anna)));

        User assignee = choreService.assignChore(house.getId(), chore.getId());

        assertThat(assignee.getId()).isEqualTo(anna.getId());
    }

    // Boundary next to "differs by one": equal counts, so the one who did it longest ago is next
    @Test
    void assignChore_equalCountsOfThisChore_returnsMemberWhoDidItLongestAgo() {
        Chore chore = storedChore(house);
        User anna = member("Anna", NOW.minusDays(10), null);
        User ben = member("Ben", NOW.minusDays(5), null);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(anna, ben));
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of(
                new ChoreCompletion(UUID.randomUUID(), NOW.minusDays(3), chore, house, ben, ben),
                new ChoreCompletion(UUID.randomUUID(), NOW.minusDays(1), chore, house, anna, anna)));

        User assignee = choreService.assignChore(house.getId(), chore.getId());

        assertThat(assignee.getId()).isEqualTo(ben.getId());
    }

    // The service must pass the whole house's log, not only this chore's: the tie is broken on other chores
    @Test
    void assignChore_tieOnThisChore_returnsMemberWithFewerCompletionsOfOtherChores() {
        Chore chore = storedChore(house);
        Chore trash = new Chore(UUID.randomUUID(), "trash", 7, 1, NOW, house);
        User anna = member("Anna", NOW.minusDays(10), null);
        User ben = member("Ben", NOW.minusDays(5), null);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(anna, ben));
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of(
                new ChoreCompletion(UUID.randomUUID(), NOW.minusDays(2), trash, house, anna, anna)));

        User assignee = choreService.assignChore(house.getId(), chore.getId());

        assertThat(assignee.getId()).isEqualTo(ben.getId());
    }

    // Covering for someone counts for the one who did it, not for the one it was assigned to
    @Test
    void assignChore_memberCoveredForHousemate_returnsHousemateWhoWasCoveredFor() {
        Chore chore = storedChore(house);
        User anna = member("Anna", NOW.minusDays(10), null);
        User ben = member("Ben", NOW.minusDays(5), null);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(anna, ben));
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of(
                new ChoreCompletion(UUID.randomUUID(), NOW.minusDays(1), chore, house, ben, anna)));

        User assignee = choreService.assignChore(house.getId(), chore.getId());

        assertThat(assignee.getId()).isEqualTo(ben.getId());
    }

    // Nobody lives there any more: there is no one to assign
    @Test
    void assignChore_everyMemberMovedOut_throwsIllegalArgument() {
        Chore chore = storedChore(house);
        User anna = member("Anna", NOW.minusDays(10), NOW.minusDays(1));
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(anna));
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of());

        assertThatThrownBy(() -> choreService.assignChore(house.getId(), chore.getId()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void assignChore_choreOfOtherHouse_throwsChoreNotFound() {
        House otherHouse = new House(UUID.randomUUID(), "Other House", "XYZ789");
        Chore chore = storedChore(otherHouse);

        assertThatThrownBy(() -> choreService.assignChore(house.getId(), chore.getId()))
                .isInstanceOf(ChoreNotFoundException.class);

        verify(userRepository, never()).findByHouseId(any(UUID.class));
    }

    @Test
    void assignChore_choreDoesNotExist_throwsChoreNotFound() {
        UUID choreId = UUID.randomUUID();
        when(choreRepository.findById(choreId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> choreService.assignChore(house.getId(), choreId))
                .isInstanceOf(ChoreNotFoundException.class);
    }

    // ---------- shared setup for turns, completions, swaps and credits ----------

    // A weekly chore created 10 days before NOW, so the current period runs from NOW - 3 days to NOW + 4 days
    private static final LocalDateTime WEEKLY_CREATED = NOW.minusDays(10);
    private static final LocalDateTime PERIOD_START = WEEKLY_CREATED.plusDays(7);

    private Chore storedWeeklyChore() {
        Chore chore = new Chore(UUID.randomUUID(), "trash", 7, 1, WEEKLY_CREATED, house);
        when(choreRepository.findById(chore.getId())).thenReturn(Optional.of(chore));
        return chore;
    }

    private void houseHas(User... members) {
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(members));
    }

    private void logHas(ChoreCompletion... completions) {
        when(choreRepository.findCompletionsByHouseId(house.getId())).thenReturn(List.of(completions));
    }

    private ChoreCompletion done(Chore chore, User assignedTo, User doneBy, LocalDateTime at) {
        return new ChoreCompletion(UUID.randomUUID(), at, chore, house, assignedTo, doneBy);
    }

    // The swap log behaves like a real one: what requestSwap saves is found again afterwards
    private List<ChoreSwap> swapLog(Chore chore) {
        List<ChoreSwap> swaps = new ArrayList<>();
        when(choreRepository.findSwaps(chore.getId(), PERIOD_START)).thenAnswer(call -> List.copyOf(swaps));
        when(choreRepository.saveSwap(any(ChoreSwap.class))).thenAnswer(call -> {
            swaps.add(call.getArgument(0));
            return call.getArgument(0);
        });
        return swaps;
    }

    private ChoreCompletion savedCompletion() {
        ArgumentCaptor<ChoreCompletion> captor = ArgumentCaptor.forClass(ChoreCompletion.class);
        verify(choreRepository).saveCompletion(captor.capture());
        return captor.getValue();
    }

    private final User anna = member("Anna", NOW.minusDays(30), null);
    private final User ben = member("Ben", NOW.minusDays(20), null);
    private final User cem = member("Cem", NOW.minusDays(15), null);

    // ---------- getTurn ----------

    @Test
    void getTurn_anyChore_periodIsTheCurrentOne() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.period().start()).isEqualTo(PERIOD_START);
        assertThat(turn.period().dueAt()).isEqualTo(PERIOD_START.plusDays(7));
    }

    @Test
    void getTurn_notDoneThisPeriod_isOpen() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.status()).isEqualTo(ChoreTurn.Status.OPEN);
    }

    // Boundary: done exactly when the period started
    @Test
    void getTurn_doneAtPeriodStart_isDone() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas(done(chore, anna, anna, PERIOD_START));

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.status()).isEqualTo(ChoreTurn.Status.DONE);
    }

    // Boundary: done just before the period started counts for the previous period
    @Test
    void getTurn_doneJustBeforePeriodStart_isOpen() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas(done(chore, anna, anna, PERIOD_START.minusSeconds(1)));

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.status()).isEqualTo(ChoreTurn.Status.OPEN);
    }

    @Test
    void getTurn_otherChoreDoneThisPeriod_isOpen() {
        Chore chore = storedWeeklyChore();
        Chore dishes = new Chore(UUID.randomUUID(), "dishes", 1, 2, WEEKLY_CREATED, house);
        houseHas(anna, ben);
        logHas(done(dishes, anna, anna, NOW.minusHours(1)));

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.status()).isEqualTo(ChoreTurn.Status.OPEN);
    }

    @Test
    void getTurn_previousPeriodNotDone_previousPeriodMissed() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.previousPeriodMissed()).isTrue();
    }

    @Test
    void getTurn_previousPeriodDone_notMissed() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas(done(chore, anna, anna, WEEKLY_CREATED.plusDays(1)));

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.previousPeriodMissed()).isFalse();
    }

    // The first period has nothing before it, so nothing can have been missed
    @Test
    void getTurn_firstPeriod_notMissed() {
        Chore chore = storedChore(house);
        houseHas(anna, ben);
        logHas();

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.previousPeriodMissed()).isFalse();
    }

    // A missed chore earns nobody a credit, so the one who missed it is still first in line
    @Test
    void getTurn_previousPeriodMissed_sameMemberStaysAssigned() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas(done(chore, ben, ben, WEEKLY_CREATED.minusDays(1)));

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.previousPeriodMissed()).isTrue();
        assertThat(turn.assignee().getId()).isEqualTo(anna.getId());
    }

    // Three members, so someone is still left to choose from after the swap
    @Test
    void getTurn_assigneeSwappedThisPeriod_nextMemberHasItBecauseOfSwap() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben, cem);
        logHas();
        swapLog(chore).add(new ChoreSwap(UUID.randomUUID(), chore, anna, PERIOD_START, NOW));

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.assignee().getId()).isEqualTo(ben.getId());
        assertThat(turn.assignment().reason()).isEqualTo(AssignmentReason.SWAPPED_IN);
    }

    // With two members, the one left after a swap is the only candidate; that reason wins so a second swap is refused
    @Test
    void getTurn_swapLeavesOneMember_reasonIsOnlyCandidate() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();
        swapLog(chore).add(new ChoreSwap(UUID.randomUUID(), chore, anna, PERIOD_START, NOW));

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.assignment().reason()).isEqualTo(AssignmentReason.ONLY_CANDIDATE);
    }

    @Test
    void getTurn_noSwaps_reasonComesFromTheRotation() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas(done(chore, anna, anna, WEEKLY_CREATED.plusDays(1)));

        ChoreTurn turn = choreService.getTurn(house.getId(), chore.getId());

        assertThat(turn.assignment().reason()).isEqualTo(AssignmentReason.FEWEST_OF_THIS_CHORE);
    }

    @Test
    void getTurn_choreOfOtherHouse_throwsChoreNotFound() {
        Chore chore = storedChore(new House(UUID.randomUUID(), "Other House", "XYZ789"));

        assertThatThrownBy(() -> choreService.getTurn(house.getId(), chore.getId()))
                .isInstanceOf(ChoreNotFoundException.class);
    }

    // ---------- completeChore ----------

    @Test
    void completeChore_assigneeDoesIt_logsAssigneeAsAssignedToAndDoneBy() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();

        choreService.completeChore(house.getId(), chore.getId(), anna.getId());

        ChoreCompletion saved = savedCompletion();
        assertThat(saved.getAssignedTo().getId()).isEqualTo(anna.getId());
        assertThat(saved.getDoneBy().getId()).isEqualTo(anna.getId());
    }

    // Covering: the completion counts for the one who did it, and still says whose turn it was
    @Test
    void completeChore_housemateCovers_logsAssigneeAsAssignedToAndCoverAsDoneBy() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();

        choreService.completeChore(house.getId(), chore.getId(), ben.getId());

        ChoreCompletion saved = savedCompletion();
        assertThat(saved.getAssignedTo().getId()).isEqualTo(anna.getId());
        assertThat(saved.getDoneBy().getId()).isEqualTo(ben.getId());
    }

    @Test
    void completeChore_valid_logsChoreHouseAndCurrentTime() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();

        choreService.completeChore(house.getId(), chore.getId(), anna.getId());

        ChoreCompletion saved = savedCompletion();
        assertThat(saved.getCompletedAt()).isEqualTo(NOW);
        assertThat(saved.getChore().getId()).isEqualTo(chore.getId());
        assertThat(saved.getHouse().getId()).isEqualTo(house.getId());
    }

    @Test
    void completeChore_valid_returnsCompletionAsSavedByRepository() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();
        ChoreCompletion stored = done(chore, anna, anna, NOW);
        when(choreRepository.saveCompletion(any(ChoreCompletion.class))).thenReturn(stored);

        ChoreCompletion result = choreService.completeChore(house.getId(), chore.getId(), anna.getId());

        assertThat(result).isSameAs(stored);
    }

    @Test
    void completeChore_alreadyDoneThisPeriod_throwsAndLogsNothing() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas(done(chore, anna, anna, PERIOD_START.plusHours(1)));

        assertThatThrownBy(() -> choreService.completeChore(house.getId(), chore.getId(), ben.getId()))
                .isInstanceOf(ChoreAlreadyDoneException.class);

        verify(choreRepository, never()).saveCompletion(any(ChoreCompletion.class));
    }

    @Test
    void completeChore_doneOnlyInPreviousPeriod_logsCompletion() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas(done(chore, anna, anna, PERIOD_START.minusSeconds(1)));

        choreService.completeChore(house.getId(), chore.getId(), ben.getId());

        verify(choreRepository).saveCompletion(any(ChoreCompletion.class));
    }

    // Users are looked up within the house, so someone from another house is not found
    @Test
    void completeChore_userNotInHouse_throwsHousemateNotFoundAndLogsNothing() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        UUID outsiderId = UUID.randomUUID();

        assertThatThrownBy(() -> choreService.completeChore(house.getId(), chore.getId(), outsiderId))
                .isInstanceOf(HousemateNotFoundException.class);

        verify(choreRepository, never()).saveCompletion(any(ChoreCompletion.class));
    }

    @Test
    void completeChore_memberMovedOut_throwsHousemateNotFound() {
        Chore chore = storedWeeklyChore();
        User movedOut = member("Dana", NOW.minusDays(30), NOW.minusDays(1));
        houseHas(anna, movedOut);

        assertThatThrownBy(() -> choreService.completeChore(house.getId(), chore.getId(), movedOut.getId()))
                .isInstanceOf(HousemateNotFoundException.class);
    }

    @Test
    void completeChore_choreOfOtherHouse_throwsChoreNotFoundAndLogsNothing() {
        Chore chore = storedChore(new House(UUID.randomUUID(), "Other House", "XYZ789"));

        assertThatThrownBy(() -> choreService.completeChore(house.getId(), chore.getId(), anna.getId()))
                .isInstanceOf(ChoreNotFoundException.class);

        verify(choreRepository, never()).saveCompletion(any(ChoreCompletion.class));
    }

    // ---------- requestSwap ----------

    @Test
    void requestSwap_assigneeAsks_savesSwapForCurrentPeriod() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();
        List<ChoreSwap> swaps = swapLog(chore);

        choreService.requestSwap(house.getId(), chore.getId(), anna.getId());

        assertThat(swaps).singleElement().satisfies(swap -> {
            assertThat(swap.getRequestedBy().getId()).isEqualTo(anna.getId());
            assertThat(swap.getChore().getId()).isEqualTo(chore.getId());
            assertThat(swap.getPeriodStart()).isEqualTo(PERIOD_START);
            assertThat(swap.getRequestedAt()).isEqualTo(NOW);
        });
    }

    @Test
    void requestSwap_assigneeAsks_returnsNextMemberInLine() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben, cem);
        logHas();
        swapLog(chore);

        User newAssignee = choreService.requestSwap(house.getId(), chore.getId(), anna.getId());

        assertThat(newAssignee.getId()).isEqualTo(ben.getId());
    }

    // The BPMN loop: the new assignee can pass it on too
    @Test
    void requestSwap_newAssigneeAlsoSwaps_passesToThirdMember() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben, cem);
        logHas();
        swapLog(chore);
        choreService.requestSwap(house.getId(), chore.getId(), anna.getId());

        User newAssignee = choreService.requestSwap(house.getId(), chore.getId(), ben.getId());

        assertThat(newAssignee.getId()).isEqualTo(cem.getId());
    }

    // A swap changes nobody's count, so nothing goes in the completion log
    @Test
    void requestSwap_assigneeAsks_logsNoCompletion() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();
        swapLog(chore);

        choreService.requestSwap(house.getId(), chore.getId(), anna.getId());

        verify(choreRepository, never()).saveCompletion(any(ChoreCompletion.class));
    }

    @Test
    void requestSwap_notTheAssignee_throwsAndSavesNoSwap() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();

        assertThatThrownBy(() -> choreService.requestSwap(house.getId(), chore.getId(), ben.getId()))
                .isInstanceOf(NotChoreAssigneeException.class);

        verify(choreRepository, never()).saveSwap(any(ChoreSwap.class));
    }

    @Test
    void requestSwap_alreadyDoneThisPeriod_throwsAndSavesNoSwap() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas(done(chore, ben, ben, NOW.minusHours(1)));

        assertThatThrownBy(() -> choreService.requestSwap(house.getId(), chore.getId(), anna.getId()))
                .isInstanceOf(ChoreAlreadyDoneException.class);

        verify(choreRepository, never()).saveSwap(any(ChoreSwap.class));
    }

    @Test
    void requestSwap_onlyMember_throwsNoSwapCandidate() {
        Chore chore = storedWeeklyChore();
        houseHas(anna);
        logHas();

        assertThatThrownBy(() -> choreService.requestSwap(house.getId(), chore.getId(), anna.getId()))
                .isInstanceOf(NoSwapCandidateException.class);

        verify(choreRepository, never()).saveSwap(any(ChoreSwap.class));
    }

    // Boundary: with two members one swap is allowed, the second has nobody left to go to
    @Test
    void requestSwap_everyoneElseAlreadySwapped_throwsNoSwapCandidate() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();
        swapLog(chore);
        choreService.requestSwap(house.getId(), chore.getId(), anna.getId());

        assertThatThrownBy(() -> choreService.requestSwap(house.getId(), chore.getId(), ben.getId()))
                .isInstanceOf(NoSwapCandidateException.class);
    }

    @Test
    void requestSwap_choreOfOtherHouse_throwsChoreNotFound() {
        Chore chore = storedChore(new House(UUID.randomUUID(), "Other House", "XYZ789"));

        assertThatThrownBy(() -> choreService.requestSwap(house.getId(), chore.getId(), anna.getId()))
                .isInstanceOf(ChoreNotFoundException.class);
    }

    @Test
    void requestSwap_anyChore_looksUpSwapsOfCurrentPeriodOnly() {
        Chore chore = storedWeeklyChore();
        houseHas(anna, ben);
        logHas();
        swapLog(chore);

        choreService.requestSwap(house.getId(), chore.getId(), anna.getId());

        verify(choreRepository, never()).findSwaps(eq(chore.getId()), eq(WEEKLY_CREATED));
    }

    // ---------- getCredits (NOW is 2 November, so the month started 1 November 00:00) ----------

    private static final LocalDateTime MONTH_START = LocalDateTime.of(2026, 11, 1, 0, 0);

    private long creditsOf(List<HousemateCredits> credits, User member) {
        return credits.stream()
                .filter(entry -> entry.housemate().getId().equals(member.getId()))
                .findFirst().orElseThrow()
                .credits();
    }

    @Test
    void getCredits_completionsThisMonth_oneCreditEach() {
        Chore chore = storedWeeklyChore();
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        houseHas(anna, ben);
        logHas(done(chore, anna, anna, NOW.minusHours(5)),
                done(chore, anna, anna, NOW.minusHours(2)));

        List<HousemateCredits> credits = choreService.getCredits(house.getId());

        assertThat(creditsOf(credits, anna)).isEqualTo(2);
    }

    @Test
    void getCredits_memberCoveredForHousemate_creditGoesToWhoDidIt() {
        Chore chore = storedWeeklyChore();
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        houseHas(anna, ben);
        logHas(done(chore, anna, ben, NOW.minusHours(2)));

        List<HousemateCredits> credits = choreService.getCredits(house.getId());

        assertThat(creditsOf(credits, ben)).isEqualTo(1);
        assertThat(creditsOf(credits, anna)).isZero();
    }

    // Boundary: done exactly at midnight on the 1st counts for the new month
    @Test
    void getCredits_doneAtStartOfMonth_counts() {
        Chore chore = storedWeeklyChore();
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        houseHas(anna);
        logHas(done(chore, anna, anna, MONTH_START));

        assertThat(creditsOf(choreService.getCredits(house.getId()), anna)).isEqualTo(1);
    }

    // Boundary: done one second before the 1st belongs to last month, so credits have reset
    @Test
    void getCredits_doneJustBeforeStartOfMonth_doesNotCount() {
        Chore chore = storedWeeklyChore();
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        houseHas(anna);
        logHas(done(chore, anna, anna, MONTH_START.minusSeconds(1)));

        assertThat(creditsOf(choreService.getCredits(house.getId()), anna)).isZero();
    }

    @Test
    void getCredits_movedOutMember_isNotListed() {
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        User movedOut = member("Dana", NOW.minusDays(30), NOW.minusDays(1));
        houseHas(anna, movedOut);
        logHas();

        List<HousemateCredits> credits = choreService.getCredits(house.getId());

        assertThat(credits).extracting(entry -> entry.housemate().getId()).containsExactly(anna.getId());
    }

    @Test
    void getCredits_houseDoesNotExist_throwsWithoutReadingTheLog() {
        when(houseRepository.existsById(house.getId())).thenReturn(false);

        assertThatThrownBy(() -> choreService.getCredits(house.getId()))
                .isInstanceOf(HouseNotFoundException.class);

        verify(choreRepository, never()).findCompletionsByHouseId(any(UUID.class));
    }

    // ---------- getChoreHistory ----------

    private ChoreCompletion historyEntry(User assignedTo, User doneBy) {
        Chore dishes = new Chore(UUID.randomUUID(), "dishes", 1, 1, NOW, house);
        return new ChoreCompletion(UUID.randomUUID(), NOW, dishes, house, assignedTo, doneBy);
    }

    @Test
    void getChoreHistory_houseHasCompletions_returnsThemAsTheRepositoryOrdersThem() {
        User tom = new User(UUID.randomUUID(), "Tom", "tom@example.com", house);
        User lisa = new User(UUID.randomUUID(), "Lisa", "lisa@example.com", house);
        List<ChoreCompletion> newestFirst = List.of(historyEntry(tom, lisa), historyEntry(tom, tom));
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        when(choreRepository.findCompletionHistory(house.getId(), null, null)).thenReturn(newestFirst);

        List<ChoreCompletion> history = choreService.getChoreHistory(house.getId(), null, null);

        assertThat(history).containsExactlyElementsOf(newestFirst);
    }

    @Test
    void getChoreHistory_withFilters_passesBothFiltersToTheRepository() {
        UUID choreId = UUID.randomUUID();
        UUID doneById = UUID.randomUUID();
        when(houseRepository.existsById(house.getId())).thenReturn(true);

        choreService.getChoreHistory(house.getId(), choreId, doneById);

        verify(choreRepository).findCompletionHistory(house.getId(), choreId, doneById);
    }

    @Test
    void getChoreHistory_noCompletions_returnsEmptyList() {
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        when(choreRepository.findCompletionHistory(house.getId(), null, null)).thenReturn(List.of());

        List<ChoreCompletion> history = choreService.getChoreHistory(house.getId(), null, null);

        assertThat(history).isEmpty();
    }

    @Test
    void getChoreHistory_houseDoesNotExist_throwsWithoutReadingTheLog() {
        when(houseRepository.existsById(house.getId())).thenReturn(false);

        assertThatThrownBy(() -> choreService.getChoreHistory(house.getId(), null, null))
                .isInstanceOf(HouseNotFoundException.class);

        verify(choreRepository, never()).findCompletionHistory(any(), any(), any());
    }
}
