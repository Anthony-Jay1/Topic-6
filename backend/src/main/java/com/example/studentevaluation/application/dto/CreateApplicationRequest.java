package com.example.studentevaluation.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Request body for creating a bonus-point application (starts as DRAFT). */
public record CreateApplicationRequest(
        @NotNull(message = "Evaluation period is required")
        Long periodId,

        @NotNull(message = "Scoring rule is required")
        Long ruleId,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotBlank(message = "Description is required")
        String description,

        @NotNull(message = "Requested points are required")
        @Positive(message = "Requested points must be positive")
        BigDecimal requestedPoints) {
}
