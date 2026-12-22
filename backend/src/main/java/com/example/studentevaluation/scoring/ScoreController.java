package com.example.studentevaluation.scoring;

import com.example.studentevaluation.security.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints for computed totals and class ranking. */
@RestController
@RequestMapping("/api/ranking")
public class ScoreController {

    private final ScoreService service;

    public ScoreController(ScoreService service) {
        this.service = service;
    }

    @GetMapping
    public List<StudentScore> ranking(@RequestParam Long periodId) {
        return service.ranking(SecurityUtils.currentUser(), periodId);
    }

    @GetMapping("/major")
    public List<StudentScore> majorRanking(@RequestParam Long majorId, @RequestParam Long periodId) {
        return service.majorRanking(SecurityUtils.currentUser(), majorId, periodId);
    }

    @GetMapping("/mine")
    public StudentScore mine(@RequestParam Long periodId) {
        return service.mine(SecurityUtils.currentUser().getId(), periodId);
    }
}
