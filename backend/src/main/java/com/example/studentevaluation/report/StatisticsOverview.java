package com.example.studentevaluation.report;

import java.math.BigDecimal;
import java.util.List;

/** Summary statistics for a period, scoped to the caller's accessible classes. */
public record StatisticsOverview(Long periodId, int studentCount, BigDecimal averageTotal,
                                 BigDecimal highestTotal, BigDecimal lowestTotal,
                                 BigDecimal totalBonusPoints, BigDecimal totalDeductionPoints,
                                 List<ClassStat> byClass) {
}
