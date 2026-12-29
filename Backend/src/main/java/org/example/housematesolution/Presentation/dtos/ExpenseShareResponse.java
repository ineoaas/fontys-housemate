package org.example.housematesolution.Presentation.dtos;

import org.example.housematesolution.Business.domain.expense.ExpenseShare;

public record ExpenseShareResponse(HousemateResponse housemate, long amountCents) {

    public static ExpenseShareResponse fromDomain(ExpenseShare share) {
        return new ExpenseShareResponse(HousemateResponse.fromDomain(share.getUser()), share.getAmountCents());
    }
}
