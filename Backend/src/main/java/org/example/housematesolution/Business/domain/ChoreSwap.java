package org.example.housematesolution.Business.domain;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

// The assignee said they can't do the chore this period, so the next housemate in line gets it.
// A swap only skips the requester for one period and never changes anyone's completion count.
@Getter
public class ChoreSwap {

    private UUID id;
    private Chore chore;
    private User requestedBy;
    private LocalDateTime periodStart;
    private LocalDateTime requestedAt;

    public ChoreSwap(UUID id, Chore chore, User requestedBy, LocalDateTime periodStart, LocalDateTime requestedAt) {
        this.id = id;
        this.chore = chore;
        this.requestedBy = requestedBy;
        this.periodStart = periodStart;
        this.requestedAt = requestedAt;
    }
}
