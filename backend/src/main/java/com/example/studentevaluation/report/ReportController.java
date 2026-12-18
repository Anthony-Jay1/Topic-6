package com.example.studentevaluation.report;

import com.example.studentevaluation.security.SecurityUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints for period statistics and the Excel export. */
@RestController
@RequestMapping("/api")
public class ReportController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/statistics")
    public StatisticsOverview statistics(@RequestParam Long periodId) {
        return service.statistics(SecurityUtils.currentUser(), periodId);
    }

    @GetMapping("/export/scores")
    public ResponseEntity<byte[]> exportScores(@RequestParam Long periodId) {
        byte[] data = service.exportScores(SecurityUtils.currentUser(), periodId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=scores_period_" + periodId + ".xlsx")
                .contentType(XLSX)
                .body(data);
    }
}
