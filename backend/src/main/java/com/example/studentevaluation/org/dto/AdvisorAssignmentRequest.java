package com.example.studentevaluation.org.dto;

import jakarta.validation.constraints.NotNull;

/** Request body for assigning an advisor to a class. */
public record AdvisorAssignmentRequest(
        @NotNull(message = "Advisor is required")
        Long advisorId,

        @NotNull(message = "Class is required")
        Long classId) {
}
