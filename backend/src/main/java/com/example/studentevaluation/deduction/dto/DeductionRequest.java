package com.example.studentevaluation.deduction.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Request body for creating a deduction record (starts PENDING_CONFIRMATION). */
public record DeductionRequest(
        @NotNull(message = "Student is required")
        Long studentId,

        @NotNull(message = "Period is required")
        Long periodId,

        @NotNull(message = "Category is required")
        Long categoryId,

        @NotBlank(message = "Reason is required")
        @Size(max = 500, message = "Reason must be at most 500 characters")
        String reason,

        @NotNull(message = "Points are required")
        @Positive(message = "Points must be positive")
        BigDecimal points) {
}
