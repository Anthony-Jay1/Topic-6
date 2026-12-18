package com.example.studentevaluation.report;

import java.math.BigDecimal;

/** Aggregate statistics for one class within a period. */
public record ClassStat(Long classId, String className, int studentCount, BigDecimal averageTotal) {
}
