package org.example.housematesolution.integration.Persistence.repositories;

import jakarta.persistence.EntityManager;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;
import org.example.housematesolution.Persistence.entities.HouseEntity;
import org.example.housematesolution.Persistence.entities.UserEntity;
import org.example.housematesolution.Persistence.repositories.ExpenseRepositoryImpl;
import org.example.housematesolution.Persistence.repositories.HouseJpaRepository;
import org.example.housematesolution.Persistence.repositories.UserJpaRepository;
import org.example.housematesolution.integration.TestcontainersConfiguration;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Runs ExpenseRepositoryImpl against a real PostgreSQL (see TestcontainersConfiguration).
// Each test runs in a transaction that is rolled back afterwards.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, ExpenseRepositoryImpl.class})
class ExpenseRepositoryImplTests {

    // Fixed times, because Postgres stores microseconds and LocalDateTime.now() can have nanoseconds
    private static final LocalDateTime MONDAY = LocalDateTime.of(2026, 11, 2, 9, 0);
    private static final LocalDateTime TUESDAY = MONDAY.plusDays(1);
    private static final LocalDateTime WEDNESDAY = MONDAY.plusDays(2);

    @Autowired
    private ExpenseRepositoryImpl expenseRepository;

    @Autowired
    private HouseJpaRepository houseJpaRepository;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Autowired
    private EntityManager entityManager;

    private House house;
    private User alice;
    private User bob;
    private House otherHouse;
    private User outsider;

    @BeforeEach
    void setUp() {
        HouseEntity houseEntity = houseJpaRepository.save(new HouseEntity(null, "Main Street", "ABC123"));
        alice = userJpaRepository.save(new UserEntity(null, "Alice", "alice@example.com", houseEntity)).toDomain();
        bob = userJpaRepository.save(new UserEntity(null, "Bob", "bob@example.com", houseEntity)).toDomain();
        house = houseEntity.toDomain();

        HouseEntity otherHouseEntity = houseJpaRepository.save(new HouseEntity(null, "Other House", "XYZ789"));
        outsider = userJpaRepository.save(new UserEntity(null, "Outsider", "outsider@example.com", otherHouseEntity)).toDomain();
        otherHouse = otherHouseEntity.toDomain();
    }

    // Writes everything to the database and forgets the cached objects, so the next read really hits Postgres
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    // Everything is for the payer, unless shares are given
    private Expense expense(String description, long amountCents, LocalDateTime spentAt, House house, User paidBy,
                            ExpenseShare... shares) {
        List<ExpenseShare> allShares = shares.length > 0
                ? List.of(shares)
                : List.of(new ExpenseShare(null, paidBy, amountCents));
        return new Expense(null, description, amountCents, ExpenseCategory.GROCERIES, spentAt, house, paidBy, allShares);
    }

    @Test
    void save_newExpense_storesAllFieldsWithGeneratedId() {
        Expense saved = expenseRepository.save(expense("Weekly shop", 1850, MONDAY, house, bob));
        flushAndClear();

        List<Expense> stored = expenseRepository.findByHouseId(house.getId());

        assertThat(stored).hasSize(1);
        Expense found = stored.getFirst();
        assertThat(found.getId()).isNotNull().isEqualTo(saved.getId());
        assertThat(found.getDescription()).isEqualTo("Weekly shop");
        assertThat(found.getAmountCents()).isEqualTo(1850);
        assertThat(found.getCategory()).isEqualTo(ExpenseCategory.GROCERIES);
        assertThat(found.getSpentAt()).isEqualTo(MONDAY);
        assertThat(found.getHouse().getId()).isEqualTo(house.getId());
        assertThat(found.getPaidBy().getId()).isEqualTo(bob.getId());
    }

    @Test
    void save_amountNotPositive_isRefusedByDatabase() {
        expenseRepository.save(expense("Free lunch", 0, MONDAY, house, alice));

        assertThatThrownBy(() -> entityManager.flush())
                .hasMessageContaining("expenses_amount_positive");
    }

    @Test
    void findByHouseId_savedOutOfOrder_returnsNewestFirst() {
        // Saved out of order on purpose
        expenseRepository.save(expense("Tuesday", 200, TUESDAY, house, alice));
        expenseRepository.save(expense("Wednesday", 300, WEDNESDAY, house, bob));
        expenseRepository.save(expense("Monday", 100, MONDAY, house, alice));
        flushAndClear();

        List<Expense> stored = expenseRepository.findByHouseId(house.getId());

        assertThat(stored).extracting(Expense::getDescription).containsExactly("Wednesday", "Tuesday", "Monday");
    }

    @Test
    void findByHouseId_otherHouseHasExpenses_returnsOnlyOwnExpenses() {
        expenseRepository.save(expense("Ours", 100, MONDAY, house, alice));
        expenseRepository.save(expense("Theirs", 200, TUESDAY, otherHouse, outsider));
        flushAndClear();

        List<Expense> stored = expenseRepository.findByHouseId(house.getId());

        assertThat(stored).extracting(Expense::getDescription).containsExactly("Ours");
    }

    // ---------- Shares ----------

    @Test
    void save_expenseWithShares_loadsThemTogetherInJoinOrder() {
        // Bob first on purpose: Alice joined earlier
        expenseRepository.save(expense("Weekly shop", 1850, MONDAY, house, bob,
                new ExpenseShare(null, bob, 850), new ExpenseShare(null, alice, 1000)));
        flushAndClear();

        List<ExpenseShare> shares = expenseRepository.findByHouseId(house.getId()).getFirst().getShares();

        assertThat(shares).extracting(share -> share.getUser().getName()).containsExactly("Alice", "Bob");
        assertThat(shares).extracting(ExpenseShare::getAmountCents).containsExactly(1000L, 850L);
        assertThat(shares).extracting(ExpenseShare::getId).doesNotContainNull();
    }

    @Test
    void save_secondShareForSamePersonOnOneExpense_isRefusedByDatabase() {
        expenseRepository.save(expense("Weekly shop", 1850, MONDAY, house, bob,
                new ExpenseShare(null, alice, 1000), new ExpenseShare(null, alice, 850)));

        assertThatThrownBy(() -> entityManager.flush())
                .hasMessageContaining("uk_expense_shares_expense_user");
    }

    // The people and shares are joined in, so the list is one query however long it is
    @Test
    void findByHouseId_severalExpensesWithShares_runsASingleQuery() {
        expenseRepository.save(expense("Monday", 200, MONDAY, house, alice,
                new ExpenseShare(null, alice, 100), new ExpenseShare(null, bob, 100)));
        expenseRepository.save(expense("Tuesday", 300, TUESDAY, house, bob,
                new ExpenseShare(null, alice, 150), new ExpenseShare(null, bob, 150)));
        flushAndClear();
        Statistics statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        List<Expense> stored = expenseRepository.findByHouseId(house.getId());

        // Two expenses, not one per share
        assertThat(stored).hasSize(2);
        assertThat(stored).allSatisfy(expense -> assertThat(expense.getShares()).hasSize(2));
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }
}
