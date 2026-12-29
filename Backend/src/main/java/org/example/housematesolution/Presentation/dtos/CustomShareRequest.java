package org.example.housematesolution.Presentation.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.example.housematesolution.Business.domain.expense.CustomShare;

import java.util.UUID;

// At least 1 cent: someone who pays nothing is left out
public record CustomShareRequest(
        @NotNull UUID housemateId,
        @Min(1) @Max(10_000_000) long amountCents
) {
    public CustomShare toDomain() {
        return new CustomShare(housemateId, amountCents);
    }
}
