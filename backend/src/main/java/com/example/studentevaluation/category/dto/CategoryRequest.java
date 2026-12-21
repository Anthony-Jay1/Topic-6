package com.example.studentevaluation.category.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Request body for creating/updating an evaluation category. */
public record CategoryRequest(
        @NotBlank(message = "Category code is required")
        @Size(max = 50, message = "Category code must be at most 50 characters")
        String code,

        @NotBlank(message = "Category name is required")
        @Size(max = 100, message = "Category name must be at most 100 characters")
        String name,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        @NotNull(message = "Active flag is required")
        Boolean active,

        @DecimalMin(value = "0.0", message = "Max score must not be negative")
        BigDecimal maxScore) {
}
