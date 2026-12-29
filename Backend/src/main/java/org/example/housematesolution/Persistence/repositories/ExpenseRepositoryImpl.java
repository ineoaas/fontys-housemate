package org.example.housematesolution.Persistence.repositories;

import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.repositories.ExpenseRepository;
import org.example.housematesolution.Persistence.entities.ExpenseEntity;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Repository
public class ExpenseRepositoryImpl implements ExpenseRepository {

    private final ExpenseJpaRepository jpa;

    public ExpenseRepositoryImpl(ExpenseJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Expense> findByHouseId(UUID houseId) {
        List<ExpenseEntity> expenseEntities = jpa.findByHouseIdOrderBySpentAtDesc(houseId);

        List<Expense> expenses = new ArrayList<>();
        for (ExpenseEntity expenseEntity : expenseEntities) {
            expenses.add(expenseEntity.toDomain());
        }
        return expenses;
    }

    @Override
    public Expense save(Expense expense) {
        return jpa.save(ExpenseEntity.fromDomain(expense)).toDomain();
    }
}
