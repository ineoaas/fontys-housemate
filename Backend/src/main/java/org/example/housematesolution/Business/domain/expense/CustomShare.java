package org.example.housematesolution.Business.domain.expense;

import java.util.UUID;

// What one housemate should pay, as typed in the form; not checked yet
public record CustomShare(UUID housemateId, long amountCents) {
}
