package org.example.housematesolution.integration.Persistence.repositories;

import jakarta.persistence.EntityManager;
import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.ChoreSwap;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Persistence.entities.ChoreEntity;
import org.example.housematesolution.Persistence.entities.HouseEntity;
import org.example.housematesolution.Persistence.entities.UserEntity;
import org.example.housematesolution.Persistence.repositories.ChoreJpaRepository;
import org.example.housematesolution.Persistence.repositories.ChoreRepositoryImpl;
import org.example.housematesolution.Persistence.repositories.HouseJpaRepository;
import org.example.housematesolution.Persistence.repositories.UserJpaRepository;
import org.example.housematesolution.integration.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Runs ChoreRepositoryImpl against a real PostgreSQL (see TestcontainersConfiguration).
// Each test runs in a transaction that is rolled back afterwards.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, ChoreRepositoryImpl.class})
class ChoreRepositoryImplTests {

    // Fixed times, because Postgres stores microseconds and LocalDateTime.now() can have nanoseconds
    private static final LocalDateTime MONDAY = LocalDateTime.of(2026, 11, 2, 9, 0);
    private static final LocalDateTime TUESDAY = MONDAY.plusDays(1);
    private static final LocalDateTime WEDNESDAY = MONDAY.plusDays(2);

    @Autowired
    private ChoreRepositoryImpl choreRepository;

    @Autowired
    private HouseJpaRepository houseJpaRepository;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Autowired
    private ChoreJpaRepository choreJpaRepository;

    @Autowired
    private EntityManager entityManager;

    private House house;
    private User alice;
    private User bob;
    private Chore dishes;
    private Chore trash;
    private User outsider;
    private Chore vacuum;

    @BeforeEach
    void setUp() {
        HouseEntity houseEntity = houseJpaRepository.save(new HouseEntity(null, "Main Street", "ABC123"));
        UserEntity aliceEntity = userJpaRepository.save(new UserEntity(null, "Alice", "alice@example.com", houseEntity));
        UserEntity bobEntity = userJpaRepository.save(new UserEntity(null, "Bob", "bob@example.com", houseEntity));
        ChoreEntity dishesEntity = choreJpaRepository.save(new ChoreEntity(null, "Dishes", 1, 1, MONDAY, houseEntity));
        ChoreEntity trashEntity = choreJpaRepository.save(new ChoreEntity(null, "Trash", 7, 2, MONDAY, houseEntity));

        HouseEntity otherHouseEntity = houseJpaRepository.save(new HouseEntity(null, "Other House", "XYZ789"));
        UserEntity outsiderEntity = userJpaRepository.save(new UserEntity(null, "Outsider", "outsider@example.com", otherHouseEntity));
        ChoreEntity vacuumEntity = choreJpaRepository.save(new ChoreEntity(null, "Vacuum", 7, 3, MONDAY, otherHouseEntity));
        outsider = outsiderEntity.toDomain();
        vacuum = vacuumEntity.toDomain();

        house = houseEntity.toDomain();
        alice = aliceEntity.toDomain();
        bob = bobEntity.toDomain();
        dishes = dishesEntity.toDomain();
        trash = trashEntity.toDomain();
    }

    // Writes everything to the database and forgets the cached objects, so the next read really hits Postgres
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void saveCompletion_newCompletion_storesAllFieldsWithGeneratedId() {
        ChoreCompletion saved = choreRepository.saveCompletion(
                new ChoreCompletion(null, MONDAY, dishes, house, alice, bob));
        flushAndClear();

        assertThat(saved.getId()).isNotNull();

        List<ChoreCompletion> stored = choreRepository.findCompletionsByChoreId(dishes.getId());
        assertThat(stored).hasSize(1);
        ChoreCompletion completion = stored.getFirst();
        assertThat(completion.getId()).isEqualTo(saved.getId());
        assertThat(completion.getCompletedAt()).isEqualTo(MONDAY);
        assertThat(completion.getChore().getId()).isEqualTo(dishes.getId());
        assertThat(completion.getHouse().getId()).isEqualTo(house.getId());
        assertThat(completion.getAssignedTo().getId()).isEqualTo(alice.getId());
        assertThat(completion.getDoneBy().getId()).isEqualTo(bob.getId());
    }

    @Test
    void saveCompletion_noAssignee_storesNullAssignee() {
        choreRepository.saveCompletion(new ChoreCompletion(null, MONDAY, dishes, house, null, alice));
        flushAndClear();

        List<ChoreCompletion> stored = choreRepository.findCompletionsByChoreId(dishes.getId());
        assertThat(stored).hasSize(1);
        assertThat(stored.getFirst().getAssignedTo()).isNull();
        assertThat(stored.getFirst().getDoneBy().getId()).isEqualTo(alice.getId());
    }

    @Test
    void findCompletionsByChoreId_savedOutOfOrder_returnsOldestFirst() {
        // Saved out of order on purpose
        choreRepository.saveCompletion(new ChoreCompletion(null, WEDNESDAY, dishes, house, alice, alice));
        choreRepository.saveCompletion(new ChoreCompletion(null, MONDAY, dishes, house, alice, alice));
        choreRepository.saveCompletion(new ChoreCompletion(null, TUESDAY, dishes, house, alice, bob));
        flushAndClear();

        List<ChoreCompletion> stored = choreRepository.findCompletionsByChoreId(dishes.getId());

        assertThat(stored)
                .extracting(ChoreCompletion::getCompletedAt)
                .containsExactly(MONDAY, TUESDAY, WEDNESDAY);
    }

    @Test
    void findCompletionsByChoreId_otherChoreHasCompletions_returnsOnlyThatChoresCompletions() {
        choreRepository.saveCompletion(new ChoreCompletion(null, MONDAY, dishes, house, alice, alice));
        choreRepository.saveCompletion(new ChoreCompletion(null, TUESDAY, trash, house, bob, bob));
        flushAndClear();

        List<ChoreCompletion> stored = choreRepository.findCompletionsByChoreId(trash.getId());

        assertThat(stored).hasSize(1);
        assertThat(stored.getFirst().getChore().getId()).isEqualTo(trash.getId());
    }

    @Test
    void findCompletionsByChoreId_choreNeverDone_returnsEmpty() {
        assertThat(choreRepository.findCompletionsByChoreId(dishes.getId())).isEmpty();
    }

    // ---------- Chores ----------

    @Test
    void save_newChore_storesAllFieldsWithGeneratedId() {
        Chore saved = choreRepository.save(new Chore(null, "mop", 3, 2, TUESDAY, house));
        flushAndClear();

        assertThat(choreRepository.findById(saved.getId())).hasValueSatisfying(chore -> {
            assertThat(chore.getName()).isEqualTo("mop");
            assertThat(chore.getIntervalDays()).isEqualTo(3);
            assertThat(chore.getEffort()).isEqualTo(2);
            assertThat(chore.getCreatedAt()).isEqualTo(TUESDAY);
            assertThat(chore.getHouse().getId()).isEqualTo(house.getId());
        });
    }

    // Household isolation at the query level: another house's chores must never show up
    @Test
    void findByHouseId_otherHouseHasChores_returnsOnlyThatHousesChores() {
        flushAndClear();

        List<Chore> chores = choreRepository.findByHouseId(house.getId());

        assertThat(chores).extracting(Chore::getName).containsExactlyInAnyOrder("Dishes", "Trash");
    }

    @Test
    void existsByHouseIdAndName_nameExistsInThatHouse_returnsTrue() {
        assertThat(choreRepository.existsByHouseIdAndName(house.getId(), "Dishes")).isTrue();
    }

    // Chore names are unique per house, not across all houses
    @Test
    void existsByHouseIdAndName_nameOnlyExistsInOtherHouse_returnsFalse() {
        assertThat(choreRepository.existsByHouseIdAndName(house.getId(), "Vacuum")).isFalse();
    }

    // ---------- findCompletionsByHouseId (the rotation reads the whole house's log) ----------

    // Household isolation: another house's completions must never influence this house's rotation
    @Test
    void findCompletionsByHouseId_otherHouseHasCompletions_returnsOnlyThatHousesCompletions() {
        choreRepository.saveCompletion(new ChoreCompletion(null, MONDAY, dishes, house, alice, alice));
        choreRepository.saveCompletion(new ChoreCompletion(null, TUESDAY, vacuum, vacuum.getHouse(), outsider, outsider));
        flushAndClear();

        List<ChoreCompletion> stored = choreRepository.findCompletionsByHouseId(house.getId());

        assertThat(stored).singleElement()
                .satisfies(completion -> assertThat(completion.getChore().getId()).isEqualTo(dishes.getId()));
    }

    @Test
    void findCompletionsByHouseId_severalChoresSavedOutOfOrder_returnsAllOldestFirst() {
        choreRepository.saveCompletion(new ChoreCompletion(null, WEDNESDAY, dishes, house, alice, alice));
        choreRepository.saveCompletion(new ChoreCompletion(null, MONDAY, trash, house, bob, bob));
        choreRepository.saveCompletion(new ChoreCompletion(null, TUESDAY, dishes, house, bob, alice));
        flushAndClear();

        List<ChoreCompletion> stored = choreRepository.findCompletionsByHouseId(house.getId());

        assertThat(stored)
                .extracting(ChoreCompletion::getCompletedAt)
                .containsExactly(MONDAY, TUESDAY, WEDNESDAY);
    }

    @Test
    void findCompletionsByHouseId_houseHasNoCompletions_returnsEmpty() {
        assertThat(choreRepository.findCompletionsByHouseId(house.getId())).isEmpty();
    }

    // ---------- Swaps ----------

    @Test
    void saveSwap_newSwap_storesAllFieldsWithGeneratedId() {
        ChoreSwap saved = choreRepository.saveSwap(new ChoreSwap(null, dishes, alice, MONDAY, TUESDAY));
        flushAndClear();

        assertThat(saved.getId()).isNotNull();
        assertThat(choreRepository.findSwaps(dishes.getId(), MONDAY)).singleElement().satisfies(swap -> {
            assertThat(swap.getId()).isEqualTo(saved.getId());
            assertThat(swap.getChore().getId()).isEqualTo(dishes.getId());
            assertThat(swap.getRequestedBy().getId()).isEqualTo(alice.getId());
            assertThat(swap.getPeriodStart()).isEqualTo(MONDAY);
            assertThat(swap.getRequestedAt()).isEqualTo(TUESDAY);
        });
    }

    // A swap only counts for the period it was asked in
    @Test
    void findSwaps_swapInOtherPeriod_returnsOnlySwapsOfThatPeriod() {
        choreRepository.saveSwap(new ChoreSwap(null, dishes, alice, MONDAY, MONDAY));
        choreRepository.saveSwap(new ChoreSwap(null, dishes, bob, TUESDAY, TUESDAY));
        flushAndClear();

        assertThat(choreRepository.findSwaps(dishes.getId(), TUESDAY))
                .singleElement()
                .satisfies(swap -> assertThat(swap.getRequestedBy().getId()).isEqualTo(bob.getId()));
    }

    @Test
    void findSwaps_otherChoreHasSwaps_returnsOnlyThatChoresSwaps() {
        choreRepository.saveSwap(new ChoreSwap(null, trash, alice, MONDAY, MONDAY));
        flushAndClear();

        assertThat(choreRepository.findSwaps(dishes.getId(), MONDAY)).isEmpty();
    }
}
