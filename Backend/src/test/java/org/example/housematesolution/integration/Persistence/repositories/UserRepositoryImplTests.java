package org.example.housematesolution.integration.Persistence.repositories;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Persistence.entities.HouseEntity;
import org.example.housematesolution.Persistence.repositories.HouseJpaRepository;
import org.example.housematesolution.Persistence.repositories.UserRepositoryImpl;
import org.example.housematesolution.integration.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Runs UserRepositoryImpl against a real PostgreSQL (see TestcontainersConfiguration).
// Each test runs in a transaction that is rolled back afterwards.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, UserRepositoryImpl.class})
class UserRepositoryImplTests {

    @Autowired
    private UserRepositoryImpl userRepository;

    @Autowired
    private HouseJpaRepository houseJpaRepository;

    @Autowired
    private EntityManager entityManager;

    private House mainStreet;
    private House otherHouse;

    @BeforeEach
    void setUp() {
        mainStreet = houseJpaRepository.save(new HouseEntity(null, "Main Street", "ABC123")).toDomain();
        otherHouse = houseJpaRepository.save(new HouseEntity(null, "Other House", "XYZ789")).toDomain();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void save_newUser_storesItWithGeneratedIdAndHouse() {
        User saved = userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        flushAndClear();

        List<User> stored = userRepository.findByHouseId(mainStreet.getId());

        assertThat(stored).singleElement().satisfies(user -> {
            assertThat(user.getId()).isEqualTo(saved.getId());
            assertThat(user.getName()).isEqualTo("Inci");
            assertThat(user.getEmail()).isEqualTo("inci@example.com");
            assertThat(user.getHouse().getId()).isEqualTo(mainStreet.getId());
        });
    }

    @Test
    void save_emailUsedInOtherHouse_isRejectedByDatabase() {
        userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        flushAndClear();

        assertThatThrownBy(() -> {
            userRepository.save(new User(null, "Someone", "inci@example.com", otherHouse));
            entityManager.flush();
        }).isInstanceOfAny(PersistenceException.class, DataIntegrityViolationException.class);
    }

    @Test
    void existsByEmail_emailUsed_returnsTrue() {
        userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        flushAndClear();

        assertThat(userRepository.existsByEmail("inci@example.com")).isTrue();
    }

    @Test
    void existsByEmail_emailNotUsed_returnsFalse() {
        userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        flushAndClear();

        assertThat(userRepository.existsByEmail("other@example.com")).isFalse();
    }

    // Household isolation at the query level: another house's members must never show up
    @Test
    void findByHouseId_otherHouseHasMembers_returnsOnlyThatHousesMembers() {
        userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        userRepository.save(new User(null, "Justin", "justin@example.com", mainStreet));
        userRepository.save(new User(null, "Outsider", "outsider@example.com", otherHouse));
        flushAndClear();

        List<User> members = userRepository.findByHouseId(mainStreet.getId());

        assertThat(members).extracting(User::getName).containsExactlyInAnyOrder("Inci", "Justin");
    }

    // ---------- joinedAt / movedOutAt (chore rotation needs the join order) ----------

    @Test
    void save_newUserWithoutJoinedAt_databaseSetsJoinedAt() {
        userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        flushAndClear();

        User stored = userRepository.findByHouseId(mainStreet.getId()).getFirst();

        assertThat(stored.getJoinedAt()).isNotNull();
    }

    // updatable = false: saving the user again (e.g. after a change) must not move them in the join order
    @Test
    void save_existingUserWithOtherJoinedAt_keepsOriginalJoinedAt() {
        User saved = userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        flushAndClear();
        LocalDateTime original = userRepository.findByHouseId(mainStreet.getId()).getFirst().getJoinedAt();

        userRepository.save(new User(saved.getId(), "Inci", "inci@example.com", mainStreet,
                original.minusYears(1), null));
        flushAndClear();

        assertThat(userRepository.findByHouseId(mainStreet.getId()).getFirst().getJoinedAt()).isEqualTo(original);
    }

    @Test
    void save_userStillLivingThere_storesNullMovedOutAt() {
        userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        flushAndClear();

        assertThat(userRepository.findByHouseId(mainStreet.getId()).getFirst().getMovedOutAt()).isNull();
    }

    @Test
    void save_userMovedOut_storesMovedOutAt() {
        LocalDateTime movedOut = LocalDateTime.of(2026, 11, 30, 12, 0);
        userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet,
                movedOut.minusMonths(6), movedOut));
        flushAndClear();

        assertThat(userRepository.findByHouseId(mainStreet.getId()).getFirst().getMovedOutAt()).isEqualTo(movedOut);
    }

    // ---------- findByEmail (login) ----------

    @Test
    void findByEmail_emailUsed_returnsThatUserWithHouse() {
        User saved = userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        flushAndClear();

        Optional<User> found = userRepository.findByEmail("inci@example.com");

        assertThat(found).hasValueSatisfying(user -> {
            assertThat(user.getId()).isEqualTo(saved.getId());
            assertThat(user.getHouse().getJoinCode()).isEqualTo("ABC123");
        });
    }

    @Test
    void findByEmail_emailNotUsed_returnsEmpty() {
        userRepository.save(new User(null, "Inci", "inci@example.com", mainStreet));
        flushAndClear();

        assertThat(userRepository.findByEmail("nobody@example.com")).isEmpty();
    }
}
