package org.example.housematesolution.Business.repositories;

import org.example.housematesolution.Business.domain.expense.Expense;

import java.util.List;
import java.util.UUID;

public interface ExpenseRepository {

    // Newest first
    List<Expense> findByHouseId(UUID houseId);

    Expense save(Expense expense);
}
