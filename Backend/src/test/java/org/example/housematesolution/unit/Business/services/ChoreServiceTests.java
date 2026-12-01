package org.example.housematesolution.unit.Business.services;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.exceptions.ChoreAlreadyExistsException;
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
    private ChoreService choreService;

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");

    @BeforeEach
    void setUp() {
        // Repositories are mocked at the Business layer boundary, so no database is needed
        choreRepository = mock(ChoreRepository.class);
        houseRepository = mock(HouseRepository.class);
        Clock fixedClock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        choreService = new ChoreService(choreRepository, houseRepository, mock(UserRepository.class), fixedClock);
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
}
