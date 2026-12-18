package com.example.studentevaluation.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body for creating/updating a major. */
public record MajorRequest(
        @NotBlank(message = "Major code is required")
        @Size(max = 30, message = "Major code must be at most 30 characters")
        String code,

        @NotBlank(message = "Major name is required")
        @Size(max = 100, message = "Major name must be at most 100 characters")
        String name) {
}
