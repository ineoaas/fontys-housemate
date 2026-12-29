package org.example.housematesolution.unit.Business.domain.expense;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExpenseTests {

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");
    private final User justin = new User(UUID.randomUUID(), "Justin", "justin@example.com", house);
    private final User mia = new User(UUID.randomUUID(), "Mia", "mia@example.com", house);

    private Expense expenseOf1850(List<ExpenseShare> shares) {
        return new Expense(null, "Weekly shop", 1850, ExpenseCategory.GROCERIES,
                LocalDateTime.of(2026, 11, 25, 18, 30), house, justin, shares);
    }

    @Test
    void newExpense_sharesAddUp_keepsTheShares() {
        List<ExpenseShare> shares = List.of(new ExpenseShare(null, justin, 1000), new ExpenseShare(null, mia, 850));

        assertThat(expenseOf1850(shares).getShares()).isEqualTo(shares);
    }

    // One cent too little and one cent too much
    @ParameterizedTest
    @ValueSource(longs = {849, 851})
    void newExpense_sharesDoNotAddUp_throws(long miasShare) {
        List<ExpenseShare> shares = List.of(new ExpenseShare(null, justin, 1000), new ExpenseShare(null, mia, miasShare));

        assertThatThrownBy(() -> expenseOf1850(shares))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("1850");
    }

    @Test
    void newExpense_noShares_throws() {
        assertThatThrownBy(() -> expenseOf1850(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
