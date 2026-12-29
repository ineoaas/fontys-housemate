package org.example.housematesolution.unit.Business.services;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.Debt;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.repositories.ExpenseRepository;
import org.example.housematesolution.Business.repositories.HouseRepository;
import org.example.housematesolution.Business.services.BalanceService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BalanceServiceTests {

    private final ExpenseRepository expenseRepository = mock(ExpenseRepository.class);
    private final HouseRepository houseRepository = mock(HouseRepository.class);
    private final BalanceService balanceService = new BalanceService(expenseRepository, houseRepository);

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");
    private final User justin = new User(UUID.randomUUID(), "Justin", "justin@example.com", house);
    private final User mia = new User(UUID.randomUUID(), "Mia", "mia@example.com", house);

    @Test
    void getBalances_houseHasExpenses_returnsDebtsFromThoseExpenses() {
        Expense shop = new Expense(UUID.randomUUID(), "Weekly shop", 1850, ExpenseCategory.GROCERIES,
                LocalDateTime.of(2026, 11, 25, 18, 30), house, justin,
                List.of(new ExpenseShare(null, justin, 1000), new ExpenseShare(null, mia, 850)));
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        when(expenseRepository.findByHouseId(house.getId())).thenReturn(List.of(shop));

        assertThat(balanceService.getBalances(house.getId())).containsExactly(new Debt(mia, justin, 850));
    }

    @Test
    void getBalances_houseDoesNotExist_throwsWithoutQueryingExpenses() {
        assertThatThrownBy(() -> balanceService.getBalances(house.getId()))
                .isInstanceOf(HouseNotFoundException.class);

        verify(expenseRepository, never()).findByHouseId(any(UUID.class));
    }
}
