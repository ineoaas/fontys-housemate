package org.example.housematesolution.Presentation.dtos;

import org.example.housematesolution.Business.domain.ChoreTurn;
import org.example.housematesolution.Business.domain.rotation.AssignmentReason;

import java.time.LocalDateTime;

public record ChoreTurnResponse(
        HousemateResponse assignee,
        AssignmentReason reason,
        long assigneeTimesDone,
        LocalDateTime periodStart,
        LocalDateTime dueAt,
        ChoreTurn.Status status,
        boolean previousPeriodMissed
) {
    public static ChoreTurnResponse fromDomain(ChoreTurn turn) {
        return new ChoreTurnResponse(
                HousemateResponse.fromDomain(turn.assignee()),
                turn.assignment().reason(),
                turn.assignment().timesDone(),
                turn.period().start(),
                turn.period().dueAt(),
                turn.status(),
                turn.previousPeriodMissed());
    }
}
