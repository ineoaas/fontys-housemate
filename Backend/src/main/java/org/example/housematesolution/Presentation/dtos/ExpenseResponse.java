package org.example.housematesolution.Presentation.dtos;

import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ExpenseResponse(
        UUID id,
        String description,
        long amountCents,
        ExpenseCategory category,
        LocalDateTime spentAt,
        HousemateResponse paidBy,
        List<ExpenseShareResponse> shares
) {
    public static ExpenseResponse fromDomain(Expense expense) {
        return new ExpenseResponse(
                expense.getId(),
                expense.getDescription(),
                expense.getAmountCents(),
                expense.getCategory(),
                expense.getSpentAt(),
                HousemateResponse.fromDomain(expense.getPaidBy()),
                expense.getShares().stream().map(ExpenseShareResponse::fromDomain).toList());
    }
}
