package org.example.housematesolution.Presentation.dtos;

import org.example.housematesolution.Business.domain.expense.Debt;

public record DebtResponse(HousemateResponse from, HousemateResponse to, long amountCents) {

    public static DebtResponse fromDomain(Debt debt) {
        return new DebtResponse(
                HousemateResponse.fromDomain(debt.from()),
                HousemateResponse.fromDomain(debt.to()),
                debt.amountCents());
    }
}
