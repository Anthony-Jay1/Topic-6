package com.example.studentevaluation.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A bonus-point application, with denormalised display fields (student name,
 * rule/category/period names) for the UI and review queues.
 */
public record BonusApplication(
        Long id,
        Long studentId, String studentName, String studentNumber,
        Long periodId, String periodName,
        Long ruleId, String ruleName, String categoryName,
        String title, String description,
        BigDecimal requestedPoints, BigDecimal approvedPoints,
        String status, int revisionNo, long version,
        LocalDateTime submittedAt, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
