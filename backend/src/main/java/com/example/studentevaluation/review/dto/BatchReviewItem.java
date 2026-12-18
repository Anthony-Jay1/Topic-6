package com.example.studentevaluation.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** One item in a batch review request. */
public record BatchReviewItem(
        @NotNull(message = "Application id is required")
        Long applicationId,

        @NotBlank(message = "Decision is required")
        String decision,

        @Size(max = 2000, message = "Comments must be at most 2000 characters")
        String comments,

        BigDecimal confirmedPoints) {
}
