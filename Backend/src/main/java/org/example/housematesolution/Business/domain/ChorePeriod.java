package org.example.housematesolution.Business.domain;

import java.time.Duration;
import java.time.LocalDateTime;

// One cycle of a recurring chore: it has to be done between start (inclusive) and dueAt (exclusive).
// Cycles run back to back from the chore's createdAt, each intervalDays long, so they are never stored.
public record ChorePeriod(LocalDateTime start, LocalDateTime dueAt) {

    public static ChorePeriod current(Chore chore, LocalDateTime now) {
        Duration length = Duration.ofDays(chore.getIntervalDays());
        long passedPeriods = Math.max(0, Duration.between(chore.getCreatedAt(), now).dividedBy(length));
        LocalDateTime start = chore.getCreatedAt().plus(length.multipliedBy(passedPeriods));
        return new ChorePeriod(start, start.plus(length));
    }

    public ChorePeriod previous() {
        Duration length = Duration.between(start, dueAt);
        return new ChorePeriod(start.minus(length), start);
    }

    public boolean contains(LocalDateTime moment) {
        return !moment.isBefore(start) && moment.isBefore(dueAt);
    }
}
