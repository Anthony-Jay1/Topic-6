package com.example.studentevaluation.review;

import com.example.studentevaluation.application.ApplicationEvent;
import com.example.studentevaluation.application.ApplicationEventRepository;
import com.example.studentevaluation.application.ApplicationRepository;
import com.example.studentevaluation.application.BonusApplication;
import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.ConflictException;
import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.org.AssignmentRepository;
import com.example.studentevaluation.org.ClassInfo;
import com.example.studentevaluation.org.StudentProfileRepository;
import com.example.studentevaluation.review.dto.BatchReviewItem;
import com.example.studentevaluation.review.dto.BatchReviewRequest;
import com.example.studentevaluation.review.dto.ReviewRequest;
import com.example.studentevaluation.security.AppUserDetails;
import com.example.studentevaluation.security.SecurityUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The two-tier review workflow.
 *
 * <p>Tier 1 (class representative): APPROVE -> PENDING_SECOND_REVIEW,
 * REJECT -> REJECTED, RETURN -> RETURNED_TO_STUDENT.</p>
 *
 * <p>Tier 2 (advisor): CONFIRM -> APPROVED (with confirmed points),
 * REJECT -> REJECTED, RETURN -> RETURNED_TO_STUDENT.</p>
 *
 * <p>Every decision is guarded by (a) the reviewer's class assignment,
 * (b) the application's current status, and (c) an optimistic version check,
 * and is recorded as an immutable audit row.</p>
 */
@Service
public class ReviewService {

    private final ReviewRepository reviewRepo;
    private final ApplicationRepository appRepo;
    private final ApplicationEventRepository eventRepo;
    private final AssignmentRepository assignmentRepo;
    private final StudentProfileRepository profileRepo;

    public ReviewService(ReviewRepository reviewRepo, ApplicationRepository appRepo,
                         ApplicationEventRepository eventRepo,
                         AssignmentRepository assignmentRepo, StudentProfileRepository profileRepo) {
        this.reviewRepo = reviewRepo;
        this.appRepo = appRepo;
        this.eventRepo = eventRepo;
        this.assignmentRepo = assignmentRepo;
        this.profileRepo = profileRepo;
    }

    // ---- first tier (class representative) ----

    public List<BonusApplication> firstTierQueue(Long reviewerId) {
        Long classId = requireRepresentative(reviewerId);
        return appRepo.findPendingFirstTierByClass(classId).stream()
                .filter(a -> !a.studentId().equals(reviewerId)) // no self-review
                .toList();
    }

    @Transactional
    public ReviewRecord firstTierReview(Long reviewerId, Long applicationId, ReviewRequest request) {
        Long classId = requireRepresentative(reviewerId);
        BonusApplication app = appRepo.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found: " + applicationId));
        if (app.studentId().equals(reviewerId)) {
            throw new BadRequestException("You cannot review your own application.");
        }
        requireStudentInClass(app.studentId(), classId);
        if (!"PENDING_FIRST_REVIEW".equals(app.status())) {
            throw new BadRequestException("Application is not pending first-tier review.");
        }
        String decision = request.decision().toUpperCase();
        String newStatus = switch (decision) {
            case "APPROVE" -> "PENDING_SECOND_REVIEW";
            case "REJECT" -> "REJECTED";
            case "RETURN" -> "RETURNED_TO_STUDENT";
            default -> throw new BadRequestException("Invalid first-tier decision: " + decision);
        };
        int updated = appRepo.transition(applicationId, newStatus, null, app.version());
        if (updated == 0) {
            throw new ConflictException("The application was modified by another request.");
        }
        Long reviewId = reviewRepo.insert(applicationId, reviewerId, app.revisionNo(), 1,
                decision, request.comments(), null);
        return reviewRepo.findById(reviewId).orElseThrow();
    }

    // ---- second tier (advisor) ----

    public List<BonusApplication> secondTierQueue(Long reviewerId) {
        List<Long> classIds = requireAdvisor(reviewerId);
        return appRepo.findPendingSecondTierByClasses(classIds);
    }

    @Transactional
    public ReviewRecord secondTierReview(Long reviewerId, Long applicationId, ReviewRequest request) {
        List<Long> classIds = requireAdvisor(reviewerId);
        return applySecondTierDecision(reviewerId, applicationId,
                request.decision(), request.comments(), request.confirmedPoints(), classIds);
    }

    @Transactional
    public List<ReviewRecord> batchSecondTierReview(Long reviewerId, BatchReviewRequest request) {
        List<Long> classIds = requireAdvisor(reviewerId);
        List<ReviewRecord> results = new ArrayList<>();
        for (BatchReviewItem item : request.items()) {
            results.add(applySecondTierDecision(reviewerId, item.applicationId(),
                    item.decision(), item.comments(), item.confirmedPoints(), classIds));
        }
        return results;
    }

    private ReviewRecord applySecondTierDecision(Long reviewerId, Long applicationId,
                                                 String rawDecision, String comments,
                                                 BigDecimal confirmedPoints, List<Long> classIds) {
        BonusApplication app = appRepo.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found: " + applicationId));
        requireStudentInClasses(app.studentId(), classIds);
        if (!"PENDING_SECOND_REVIEW".equals(app.status())) {
            throw new BadRequestException("Application is not pending second-tier review.");
        }
        String decision = rawDecision.toUpperCase();
        String newStatus;
        BigDecimal points;
        switch (decision) {
            case "CONFIRM" -> {
                if (confirmedPoints == null || confirmedPoints.compareTo(BigDecimal.ZERO) < 0) {
                    throw new BadRequestException("Confirmed points are required and must be >= 0.");
                }
                newStatus = "APPROVED";
                points = confirmedPoints;
            }
            case "REJECT" -> {
                newStatus = "REJECTED";
                points = null;
            }
            case "RETURN" -> {
                newStatus = "RETURNED_TO_STUDENT";
                points = null;
            }
            default -> throw new BadRequestException("Invalid second-tier decision: " + decision);
        }
        int updated = appRepo.transition(applicationId, newStatus, points, app.version());
        if (updated == 0) {
            throw new ConflictException("The application was modified by another request.");
        }
        Long reviewId = reviewRepo.insert(applicationId, reviewerId, app.revisionNo(), 2,
                decision, comments, points);
        return reviewRepo.findById(reviewId).orElseThrow();
    }

    // ---- history ----

    public List<ReviewRecord> reviewHistory(Long applicationId) {
        var user = SecurityUtils.currentUser();
        var app = appRepo.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found: " + applicationId));
        boolean allowed = user.getRoles().contains("ADMINISTRATOR")
                || app.studentId().equals(user.getId())
                || isReviewerOfClass(user, app.studentId());
        if (!allowed) {
            throw new AccessDeniedException("You cannot view this application's review history.");
        }
        return reviewRepo.findByApplication(applicationId);
    }

    /** Merged chronological timeline: the student's submission events + every review decision. */
    public List<TimelineEvent> timeline(Long applicationId) {
        var user = SecurityUtils.currentUser();
        var app = appRepo.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found: " + applicationId));
        boolean allowed = user.getRoles().contains("ADMINISTRATOR")
                || app.studentId().equals(user.getId())
                || isReviewerOfClass(user, app.studentId());
        if (!allowed) {
            throw new AccessDeniedException("You cannot view this application's timeline.");
        }

        List<TimelineEvent> events = new ArrayList<>();
        for (ApplicationEvent e : eventRepo.findByApplication(applicationId)) {
            events.add(new TimelineEvent("SUBMISSION", e.actorName(), e.action(), null, null,
                    null, e.revisionNo(), e.occurredAt()));
        }
        for (ReviewRecord r : reviewRepo.findByApplication(applicationId)) {
            events.add(new TimelineEvent("REVIEW", r.reviewerName(), r.decision(), r.reviewTier(),
                    r.comments(), r.confirmedPoints(), r.revisionNo(), r.reviewedAt()));
        }
        events.sort(Comparator.comparing(TimelineEvent::at));
        return events;
    }

    // ---- helpers ----

    private Long requireRepresentative(Long reviewerId) {
        return assignmentRepo.findClassByRepresentative(reviewerId)
                .map(ClassInfo::id)
                .orElseThrow(() -> new BadRequestException(
                        "You are not assigned as a class representative."));
    }

    private List<Long> requireAdvisor(Long reviewerId) {
        List<ClassInfo> classes = assignmentRepo.findClassesByAdvisor(reviewerId);
        if (classes.isEmpty()) {
            throw new BadRequestException("You are not assigned to any classes as an advisor.");
        }
        return classes.stream().map(ClassInfo::id).toList();
    }

    private void requireStudentInClass(Long studentId, Long classId) {
        var profile = profileRepo.findByUserId(studentId)
                .orElseThrow(() -> new BadRequestException("Student profile not found."));
        if (!profile.classId().equals(classId)) {
            throw new AccessDeniedException("You can only review applications from your own class.");
        }
    }

    private void requireStudentInClasses(Long studentId, List<Long> classIds) {
        var profile = profileRepo.findByUserId(studentId)
                .orElseThrow(() -> new BadRequestException("Student profile not found."));
        if (!classIds.contains(profile.classId())) {
            throw new AccessDeniedException("You can only review applications from your assigned classes.");
        }
    }

    private boolean isReviewerOfClass(AppUserDetails user, Long studentId) {
        var profile = profileRepo.findByUserId(studentId).orElse(null);
        if (profile == null) {
            return false;
        }
        Long classId = profile.classId();
        if (user.getRoles().contains("CLASS_REPRESENTATIVE")) {
            return assignmentRepo.findClassByRepresentative(user.getId())
                    .map(c -> c.id().equals(classId)).orElse(false);
        }
        if (user.getRoles().contains("ADVISOR")) {
            return assignmentRepo.findClassesByAdvisor(user.getId()).stream()
                    .anyMatch(c -> c.id().equals(classId));
        }
        return false;
    }
}
