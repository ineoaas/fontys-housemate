package org.example.housematesolution.integration.Persistence.repositories;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Persistence.repositories.HouseRepositoryImpl;
import org.example.housematesolution.integration.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Runs HouseRepositoryImpl against a real PostgreSQL (see TestcontainersConfiguration).
// Each test runs in a transaction that is rolled back afterwards.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, HouseRepositoryImpl.class})
class HouseRepositoryImplTests {

    @Autowired
    private HouseRepositoryImpl houseRepository;

    @Autowired
    private EntityManager entityManager;

    // Writes everything to the database and forgets the cached objects, so the next read really hits Postgres
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void save_newHouse_storesItWithGeneratedId() {
        House saved = houseRepository.save(new House(null, "Main Street", "ABC123"));
        flushAndClear();

        Optional<House> found = houseRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Main Street");
        assertThat(found.get().getJoinCode()).isEqualTo("ABC123");
    }

    @Test
    void save_joinCodeUsedByOtherHouse_isRejectedByDatabase() {
        houseRepository.save(new House(null, "Main Street", "ABC123"));
        flushAndClear();

        assertThatThrownBy(() -> {
            houseRepository.save(new House(null, "Other House", "ABC123"));
            entityManager.flush();
        }).isInstanceOfAny(PersistenceException.class, DataIntegrityViolationException.class);
    }

    @Test
    void findById_unknownId_returnsEmpty() {
        assertThat(houseRepository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void findByJoinCode_codeExists_returnsThatHouse() {
        House saved = houseRepository.save(new House(null, "Main Street", "ABC123"));
        houseRepository.save(new House(null, "Other House", "XYZ789"));
        flushAndClear();

        Optional<House> found = houseRepository.findByJoinCode("ABC123");

        assertThat(found).map(House::getId).contains(saved.getId());
    }

    @Test
    void findByJoinCode_unknownCode_returnsEmpty() {
        houseRepository.save(new House(null, "Main Street", "ABC123"));
        flushAndClear();

        assertThat(houseRepository.findByJoinCode("NOPE00")).isEmpty();
    }

    // The service uppercases codes before looking them up, so the query itself must be exact
    @Test
    void findByJoinCode_lowercaseCode_returnsEmpty() {
        houseRepository.save(new House(null, "Main Street", "ABC123"));
        flushAndClear();

        assertThat(houseRepository.findByJoinCode("abc123")).isEmpty();
    }

    @Test
    void existsByJoinCode_codeExists_returnsTrue() {
        houseRepository.save(new House(null, "Main Street", "ABC123"));
        flushAndClear();

        assertThat(houseRepository.existsByJoinCode("ABC123")).isTrue();
    }

    @Test
    void existsByJoinCode_unknownCode_returnsFalse() {
        houseRepository.save(new House(null, "Main Street", "ABC123"));
        flushAndClear();

        assertThat(houseRepository.existsByJoinCode("NOPE00")).isFalse();
    }
}
