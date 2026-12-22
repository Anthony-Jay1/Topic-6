package com.example.studentevaluation.review;

import com.example.studentevaluation.application.BonusApplication;
import com.example.studentevaluation.review.dto.BatchReviewRequest;
import com.example.studentevaluation.review.dto.ReviewRequest;
import com.example.studentevaluation.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints for the two-tier review workflow and review history. */
@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    // ---- first tier (class representative) ----

    @GetMapping("/reviews/first-tier")
    public List<BonusApplication> firstTierQueue() {
        return service.firstTierQueue(SecurityUtils.currentUser().getId());
    }

    @PostMapping("/reviews/{applicationId}/first-tier")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewRecord firstTierReview(@PathVariable Long applicationId,
                                        @Valid @RequestBody ReviewRequest request) {
        return service.firstTierReview(SecurityUtils.currentUser().getId(), applicationId, request);
    }

    // ---- second tier (advisor) ----

    @GetMapping("/reviews/second-tier")
    public List<BonusApplication> secondTierQueue() {
        return service.secondTierQueue(SecurityUtils.currentUser().getId());
    }

    @PostMapping("/reviews/{applicationId}/second-tier")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewRecord secondTierReview(@PathVariable Long applicationId,
                                         @Valid @RequestBody ReviewRequest request) {
        return service.secondTierReview(SecurityUtils.currentUser().getId(), applicationId, request);
    }

    @PostMapping("/reviews/second-tier/batch")
    @ResponseStatus(HttpStatus.CREATED)
    public List<ReviewRecord> batchSecondTierReview(@Valid @RequestBody BatchReviewRequest request) {
        return service.batchSecondTierReview(SecurityUtils.currentUser().getId(), request);
    }

    // ---- history ----

    @GetMapping("/applications/{applicationId}/reviews")
    public List<ReviewRecord> reviewHistory(@PathVariable Long applicationId) {
        return service.reviewHistory(applicationId);
    }

    @GetMapping("/applications/{applicationId}/timeline")
    public List<TimelineEvent> timeline(@PathVariable Long applicationId) {
        return service.timeline(applicationId);
    }
}
