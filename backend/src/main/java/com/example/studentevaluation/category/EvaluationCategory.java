package com.example.studentevaluation.category;

/** A configurable evaluation category (e.g. Academic Performance). */
public record EvaluationCategory(Long id, String code, String name, String description,
                                 boolean active) {
}
