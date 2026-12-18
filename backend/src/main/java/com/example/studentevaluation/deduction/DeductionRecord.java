package com.example.studentevaluation.deduction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A disciplinary deduction record. Only {@code CONFIRMED} deductions reduce a total score. */
public record DeductionRecord(Long id, Long studentId, String studentName, String studentNumber,
                              Long classId, String className, Long periodId, Long categoryId,
                              String categoryName, String reason, BigDecimal points, String status,
                              Long enteredBy, String enteredByName, Long confirmedBy,
                              String confirmedByName, LocalDateTime createdAt,
                              LocalDateTime confirmedAt) {
}
