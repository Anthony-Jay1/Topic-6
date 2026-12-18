package com.example.studentevaluation.category.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Request body for creating/updating a scoring rule. */
public record RuleRequest(
        @NotNull(message = "Category is required")
        Long categoryId,

        @NotBlank(message = "Rule name is required")
        @Size(max = 150, message = "Rule name must be at most 150 characters")
        String name,

        @NotNull(message = "Default points are required")
        @DecimalMin(value = "0", message = "Default points must be >= 0")
        BigDecimal defaultPoints,

        @NotNull(message = "Active flag is required")
        Boolean active) {
}
