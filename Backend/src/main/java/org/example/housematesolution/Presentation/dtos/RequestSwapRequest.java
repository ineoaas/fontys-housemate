package org.example.housematesolution.Presentation.dtos;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

// There is no authentication yet, so the frontend sends who asks for the swap
public record RequestSwapRequest(@NotNull UUID requestedById) {
}
