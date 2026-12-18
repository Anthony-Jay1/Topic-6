package com.example.studentevaluation.deduction.dto;

import jakarta.validation.constraints.NotBlank;

/** Request body for confirming or rejecting a pending deduction. */
public record DeductionDecisionRequest(
        @NotBlank(message = "Decision is required")
        String decision) {
}
