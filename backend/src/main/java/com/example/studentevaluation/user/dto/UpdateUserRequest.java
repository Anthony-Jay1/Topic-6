package com.example.studentevaluation.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request body for updating a user's profile, enabled state and roles. */
public record UpdateUserRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        @NotNull(message = "Enabled flag is required")
        Boolean enabled,

        @NotEmpty(message = "At least one role is required")
        List<String> roles) {
}
