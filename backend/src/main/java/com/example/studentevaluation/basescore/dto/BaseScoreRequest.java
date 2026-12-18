package com.example.studentevaluation.basescore.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Request body for entering or updating a base score. */
public record BaseScoreRequest(
        @NotNull(message = "Student is required")
        Long studentId,

        @NotNull(message = "Period is required")
        Long periodId,

        @NotNull(message = "Score is required")
        @DecimalMin(value = "0.0", message = "Score must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "Score must be between 0 and 100")
        BigDecimal score) {
}
