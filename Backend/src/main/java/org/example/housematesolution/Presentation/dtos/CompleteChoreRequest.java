package org.example.housematesolution.Presentation.dtos;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

// There is no authentication yet, so the frontend sends who did the chore
public record CompleteChoreRequest(@NotNull UUID doneById) {
}
