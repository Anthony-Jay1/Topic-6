package com.example.studentevaluation.scoring;

import java.math.BigDecimal;

/**
 * A student's computed total for one period:
 * {@code total = base + approved bonus - confirmed deductions}.
 * The {@code rank} field is assigned by {@link ScoreService} after sorting.
 */
public record StudentScore(Long studentId, String studentName, String studentNumber,
                           Long classId, String className, Long periodId,
                           BigDecimal baseScore, BigDecimal bonusPoints, BigDecimal deductionPoints,
                           BigDecimal total, int rank) {

    public StudentScore withRank(int newRank) {
        return new StudentScore(studentId, studentName, studentNumber, classId, className,
                periodId, baseScore, bonusPoints, deductionPoints, total, newRank);
    }
}
