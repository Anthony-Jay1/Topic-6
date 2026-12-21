package com.example.studentevaluation.scoring;

import java.math.BigDecimal;

/**
 * A student's computed total for one period:
 * {@code total = base + effective (capped) bonus - confirmed deductions}.
 *
 * <p>{@code bonusPoints} is the <em>effective</em> bonus after per-category caps
 * are applied (CR-6A); {@code rawBonusPoints} is the uncapped sum of all approved
 * points. The {@code rank} field is assigned by {@link ScoreService} after sorting.</p>
 */
public record StudentScore(Long studentId, String studentName, String studentNumber,
                           Long classId, String className, Long periodId,
                           BigDecimal baseScore, BigDecimal bonusPoints, BigDecimal rawBonusPoints,
                           BigDecimal deductionPoints, BigDecimal total, int rank) {

    public StudentScore withRank(int newRank) {
        return new StudentScore(studentId, studentName, studentNumber, classId, className,
                periodId, baseScore, bonusPoints, rawBonusPoints, deductionPoints, total, newRank);
    }
}
