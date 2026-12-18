package com.example.studentevaluation.basescore;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A student's base academic score for one evaluation period. */
public record BaseScore(Long id, Long studentId, String studentName, String studentNumber,
                        Long classId, String className, Long periodId, BigDecimal score,
                        Long enteredBy, String enteredByName, LocalDateTime updatedAt) {
}
