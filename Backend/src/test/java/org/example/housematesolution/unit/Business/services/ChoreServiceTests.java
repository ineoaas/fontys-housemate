package org.example.housematesolution.unit.Business.services;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.exceptions.ChoreAlreadyExistsException;
import org.example.housematesolution.Business.exceptions.ChoreNotFoundException;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
}
