package org.example.housematesolution.Business.domain.expense;

import org.example.housematesolution.Business.domain.User;

// from still has to pay this amount to to
public record Debt(User from, User to, long amountCents) {
}
