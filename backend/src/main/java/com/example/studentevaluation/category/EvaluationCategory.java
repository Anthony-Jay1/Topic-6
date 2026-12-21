package com.example.studentevaluation.category;

import java.math.BigDecimal;

/**
 * A configurable evaluation category (e.g. Academic Performance).
 * {@code maxScore} is an optional per-category cap (CR-6A): when non-null, the
 * category's approved bonus points are capped at this value; when null, the
 * category is uncapped.
 */
public record EvaluationCategory(Long id, String code, String name, String description,
                                 boolean active, BigDecimal maxScore) {
}
