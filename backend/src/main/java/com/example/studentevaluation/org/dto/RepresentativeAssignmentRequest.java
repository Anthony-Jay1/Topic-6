package com.example.studentevaluation.org.dto;

import jakarta.validation.constraints.NotNull;

/** Request body for assigning a class representative to a class. */
public record RepresentativeAssignmentRequest(
        @NotNull(message = "User is required")
        Long userId,

        @NotNull(message = "Class is required")
        Long classId) {
}
