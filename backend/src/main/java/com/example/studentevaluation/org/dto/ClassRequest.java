package com.example.studentevaluation.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request body for creating/updating a class. */
public record ClassRequest(
        @NotNull(message = "Major is required")
        Long majorId,

        @NotBlank(message = "Class code is required")
        @Size(max = 30, message = "Class code must be at most 30 characters")
        String code,

        @NotBlank(message = "Class name is required")
        @Size(max = 100, message = "Class name must be at most 100 characters")
        String name) {
}
