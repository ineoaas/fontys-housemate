package org.example.housematesolution.unit.Business.domain.expense;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.BalanceCalculator;
import org.example.housematesolution.Business.domain.expense.Debt;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;
import org.example.housematesolution.Business.domain.expense.ShareAllocator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BalanceCalculatorTests {

    private static final LocalDateTime FIRST_DAY = LocalDateTime.of(2026, 9, 1, 12, 0);

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");
    private final User justin = member("Justin", 0);
    private final User mia = member("Mia", 1);
    private final User tom = member("Tom", 2);
    private final User sam = member("Sam", 3);

    private final BalanceCalculator calculator = new BalanceCalculator();

    private User member(String name, int joinedAfterDays) {
        return new User(UUID.randomUUID(), name, name + "@example.com", house, FIRST_DAY.plusDays(joinedAfterDays), null);
    }

    private Expense expense(User paidBy, long amountCents, List<ExpenseShare> shares) {
        return new Expense(UUID.randomUUID(), "Shop", amountCents, ExpenseCategory.GROCERIES,
                FIRST_DAY.plusMonths(2), house, paidBy, shares);
    }

    private Expense evenly(User paidBy, long amountCents, User... participants) {
        return expense(paidBy, amountCents, new ShareAllocator().splitEvenly(amountCents, List.of(participants)));
    }

    // The worked example from the user story
    private List<Expense> exampleExpenses() {
        return List.of(
                evenly(justin, 3840, justin, mia, tom, sam), // Weekly shop
                evenly(tom, 6200, justin, mia, tom, sam),    // Electricity
                evenly(mia, 2750, justin, mia, tom),         // Pizza night
                evenly(sam, 890, justin, mia, tom, sam),     // Toilet paper
                evenly(mia, 420, justin, mia, tom, sam),     // Dish soap
                evenly(justin, 3400, justin, mia, tom, sam), // Internet
                evenly(tom, 1280, justin, mia, tom, sam),    // Coffee beans
                evenly(sam, 4140, mia, tom, sam));           // Sushi
    }

    // Above zero gets money back, below zero owes
    private static long totalOf(User person, List<Debt> debts) {
        long getsBack = debts.stream().filter(debt -> debt.to() == person).mapToLong(Debt::amountCents).sum();
        long owes = debts.stream().filter(debt -> debt.from() == person).mapToLong(Debt::amountCents).sum();
        return getsBack - owes;
    }

    @Test
    void calculate_exampleExpenses_givesOneNetDebtPerPairInJoinOrder() {
        List<Debt> debts = calculator.calculate(exampleExpenses());

        assertThat(debts).containsExactly(
                new Debt(mia, justin, 788),
                new Debt(justin, tom, 60),
                new Debt(sam, justin, 1587),
                new Debt(mia, tom, 849),
                new Debt(mia, sam, 1498),
                new Debt(sam, tom, 268));
    }

    @Test
    void calculate_exampleExpenses_givesExpectedTotalPerPersonThatAddUpToZero() {
        List<Debt> debts = calculator.calculate(exampleExpenses());

        List<Long> totals = List.of(totalOf(justin, debts), totalOf(mia, debts), totalOf(tom, debts), totalOf(sam, debts));

        assertThat(totals).containsExactly(2315L, -3135L, 1177L, -357L);
        assertThat(totals.stream().mapToLong(Long::longValue).sum()).isZero();
    }

    @Test
    void calculate_expensesInOtherOrder_givesTheSameResult() {
        assertThat(calculator.calculate(exampleExpenses().reversed()))
                .isEqualTo(calculator.calculate(exampleExpenses()));
    }

    @Test
    void calculate_onlyOwnShareInOwnExpense_isNeverADebt() {
        assertThat(calculator.calculate(List.of(evenly(justin, 1000, justin)))).isEmpty();
    }

    // Justin's share is 500 of Mia's expense; Mia's share of Justin's expense is one cent less, the same, or more
    @ParameterizedTest(name = "Mia owes {0} -> {1} debts")
    @CsvSource({"499, 1", "500, 0", "501, 1"})
    void calculate_debtsBothWays_leavesOutOnlyPairsThatAreSquare(long miasShare, int expectedDebts) {
        List<Debt> debts = calculator.calculate(List.of(
                expense(mia, 500, List.of(new ExpenseShare(null, justin, 500))),
                expense(justin, miasShare, List.of(new ExpenseShare(null, mia, miasShare)))));

        assertThat(debts).hasSize(expectedDebts);
        assertThat(debts).allSatisfy(debt -> assertThat(debt.amountCents()).isEqualTo(1));
    }

    // Justin owes Mia and Mia owes Tom: Justin doesn't suddenly owe Tom
    @Test
    void calculate_chainOfDebts_isNotSimplified() {
        List<Debt> debts = calculator.calculate(List.of(
                evenly(mia, 1000, justin),
                evenly(tom, 1000, mia)));

        assertThat(debts).containsExactly(new Debt(justin, mia, 1000), new Debt(mia, tom, 1000));
    }

    @Test
    void calculate_personMovedOut_keepsTheirDebt() {
        User olga = new User(UUID.randomUUID(), "Olga", "olga@example.com", house,
                FIRST_DAY.plusDays(4), FIRST_DAY.plusMonths(3));

        List<Debt> debts = calculator.calculate(List.of(evenly(justin, 1000, justin, olga)));

        assertThat(debts).containsExactly(new Debt(olga, justin, 500));
    }

    @Test
    void calculate_noExpenses_isEmpty() {
        assertThat(calculator.calculate(List.of())).isEmpty();
    }
}
