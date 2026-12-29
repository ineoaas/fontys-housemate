package org.example.housematesolution.Business.domain.expense;

import org.example.housematesolution.Business.domain.User;

import java.util.UUID;

// The part of an expense that one housemate pays for
public class ExpenseShare {

    private UUID id;
    private User user;
    private long amountCents;

    public ExpenseShare(UUID id, User user, long amountCents) {
        this.id = id;
        this.user = user;
        this.amountCents = amountCents;
    }

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public long getAmountCents() {
        return amountCents;
    }
}
