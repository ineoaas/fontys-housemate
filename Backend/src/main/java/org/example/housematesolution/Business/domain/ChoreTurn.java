package org.example.housematesolution.Business.domain;

import org.example.housematesolution.Business.domain.rotation.Assignment;

// Where a chore stands in its current period. Worked out from the completion and swap logs, never stored.
public record ChoreTurn(Chore chore, ChorePeriod period, Assignment assignment, Status status,
                        boolean previousPeriodMissed) {

    public enum Status { OPEN, DONE }

    public User assignee() {
        return assignment.assignee();
    }

    public boolean isDone() {
        return status == Status.DONE;
    }
}
