package org.example.housematesolution.Presentation.dtos;

import org.example.housematesolution.Business.domain.ChoreCompletion;

import java.time.LocalDateTime;
import java.util.UUID;

// assignedTo and doneBy differ when a housemate covered for the assignee
public record ChoreCompletionResponse(
        UUID id,
        UUID choreId,
        LocalDateTime completedAt,
        HousemateResponse assignedTo,
        HousemateResponse doneBy
) {
    public static ChoreCompletionResponse fromDomain(ChoreCompletion completion) {
        return new ChoreCompletionResponse(
                completion.getId(),
                completion.getChore().getId(),
                completion.getCompletedAt(),
                HousemateResponse.fromDomain(completion.getAssignedTo()),
                HousemateResponse.fromDomain(completion.getDoneBy()));
    }
}
