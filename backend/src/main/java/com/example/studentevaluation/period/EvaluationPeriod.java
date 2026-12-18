package com.example.studentevaluation.period;

import java.time.LocalDate;

/** An evaluation period (semester / academic cycle). */
public record EvaluationPeriod(Long id, String name, LocalDate startDate, LocalDate endDate,
                               String status) {
}
