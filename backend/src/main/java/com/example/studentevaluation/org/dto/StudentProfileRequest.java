package com.example.studentevaluation.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request body for creating/updating a student profile. */
public record StudentProfileRequest(
        @NotNull(message = "User is required")
        Long userId,

        @NotBlank(message = "Student number is required")
        @Size(max = 30, message = "Student number must be at most 30 characters")
        String studentNumber,

        @NotNull(message = "Class is required")
        Long classId) {
}
