package org.example.housematesolution.Presentation.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Body of POST /sessions: log back in with your email and your house's join code
public record CreateSessionRequest(
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(max = 20) String joinCode
) {
}
