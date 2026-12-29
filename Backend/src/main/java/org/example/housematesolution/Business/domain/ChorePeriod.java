package org.example.housematesolution.Business.domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

// One cycle of a recurring chore: it has to be done between start (inclusive) and dueAt (exclusive).
// Cycles run back to back from the chore's createdAt, each intervalDays long, so they are never stored.
public record ChorePeriod(LocalDateTime start, LocalDateTime dueAt) {

    public static ChorePeriod current(Chore chore, LocalDateTime now) {
        int days = chore.getIntervalDays();
        long passedPeriods = Math.max(0, ChronoUnit.DAYS.between(chore.getCreatedAt(), now) / days);
        LocalDateTime start = chore.getCreatedAt().plusDays(passedPeriods * days);
        return new ChorePeriod(start, start.plusDays(days));
    }

    public ChorePeriod previous() {
        long days = ChronoUnit.DAYS.between(start, dueAt);
        return new ChorePeriod(start.minusDays(days), start);
    }

    public boolean contains(LocalDateTime moment) {
        return !moment.isBefore(start) && moment.isBefore(dueAt);
    }
}
