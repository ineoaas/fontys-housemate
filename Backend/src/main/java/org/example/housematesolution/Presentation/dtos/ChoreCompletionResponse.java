package org.example.housematesolution.Presentation.dtos;

import org.example.housematesolution.Business.domain.ChoreCompletion;

import java.time.LocalDateTime;
import java.util.UUID;

// assignedTo and doneBy differ when a housemate covered for the assignee; assignedTo can be null
public record ChoreCompletionResponse(
        UUID id,
        UUID choreId,
        String choreName,
        LocalDateTime completedAt,
        HousemateResponse assignedTo,
        HousemateResponse doneBy
) {
    public static ChoreCompletionResponse fromDomain(ChoreCompletion completion) {
        HousemateResponse assignedTo = completion.getAssignedTo() == null
                ? null
                : HousemateResponse.fromDomain(completion.getAssignedTo());
        return new ChoreCompletionResponse(
                completion.getId(),
                completion.getChore().getId(),
                completion.getChore().getName(),
                completion.getCompletedAt(),
                assignedTo,
                HousemateResponse.fromDomain(completion.getDoneBy()));
    }
}
