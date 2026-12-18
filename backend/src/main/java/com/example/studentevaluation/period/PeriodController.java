package com.example.studentevaluation.period;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Returns the evaluation periods that are currently open for applications. */
@RestController
@RequestMapping("/api/periods")
public class PeriodController {

    private final PeriodRepository repo;

    public PeriodController(PeriodRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/open")
    public List<EvaluationPeriod> openPeriods() {
        return repo.findOpen();
    }
}
