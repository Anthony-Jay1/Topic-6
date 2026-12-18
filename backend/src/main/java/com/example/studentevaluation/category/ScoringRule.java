package com.example.studentevaluation.category;

import java.math.BigDecimal;

/** A scoring rule under a category, with its default point value. */
public record ScoringRule(Long id, Long categoryId, String categoryName, String name,
                          BigDecimal defaultPoints, boolean active) {
}
