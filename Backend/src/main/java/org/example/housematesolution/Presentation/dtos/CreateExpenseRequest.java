package org.example.housematesolution.Presentation.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;

import java.util.List;
import java.util.UUID;

// Amounts are whole cents; the maximum is 100,000 euros.
// A request has participantIds for an even split, or customShares for a custom one.
public record CreateExpenseRequest(
        @NotBlank @Size(max = 100) String description,
        @Min(1) @Max(10_000_000) long amountCents,
        @NotNull ExpenseCategory category,
        @NotNull UUID paidById,
        @Size(min = 1) List<@NotNull UUID> participantIds,
        @Size(min = 1) List<@NotNull @Valid CustomShareRequest> customShares
) {
    @AssertTrue(message = "send either participantIds or customShares")
    public boolean isOneKindOfSplit() {
        return (participantIds == null) != (customShares == null);
    }
}
