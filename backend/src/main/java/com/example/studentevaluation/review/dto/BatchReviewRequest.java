package com.example.studentevaluation.review.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** Request body for batch second-tier review. */
public record BatchReviewRequest(
        @NotEmpty(message = "At least one review item is required")
        @Valid
        List<BatchReviewItem> items) {
}
