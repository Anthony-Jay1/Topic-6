package com.example.studentevaluation.review;

import com.example.studentevaluation.application.ApplicationEventRepository;
import com.example.studentevaluation.application.ApplicationRepository;
import com.example.studentevaluation.application.BonusApplication;
import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.ConflictException;
import com.example.studentevaluation.org.AssignmentRepository;
import com.example.studentevaluation.org.ClassInfo;
import com.example.studentevaluation.org.StudentProfileInfo;
import com.example.studentevaluation.org.StudentProfileRepository;
import com.example.studentevaluation.review.dto.BatchReviewItem;
import com.example.studentevaluation.review.dto.BatchReviewRequest;
import com.example.studentevaluation.review.dto.ReviewRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock ReviewRepository reviewRepo;
    @Mock ApplicationRepository appRepo;
    @Mock ApplicationEventRepository eventRepo;
    @Mock AssignmentRepository assignmentRepo;
    @Mock StudentProfileRepository profileRepo;
    @InjectMocks ReviewService service;

    private final ClassInfo class1 = new ClassInfo(1L, 1L, "SE", "Software Engineering", "SE2401", "Class 2401");

    private BonusApplication app(long id, long studentId, String status, long version) {
        return new BonusApplication(id, studentId, "Name", "S2001", 1L, "Period",
                1L, "Rule", "Category", "Title", "Desc", new BigDecimal("10"),
                null, status, 1, version, null, null, null);
    }

    private StudentProfileInfo profile(long userId, long classId) {
        return new StudentProfileInfo(userId, "user" + userId, "Name", "S" + userId,
                classId, "SE2401", "Class 2401");
    }

    private ReviewRecord record(long id, String decision) {
        return new ReviewRecord(id, 1L, 3L, "Rep Wang", 1, 1, decision,
                "ok", null, LocalDateTime.now());
    }

    // ---- first tier ----

    @Test
    void firstTierApprove_advancesToPendingSecondReview() {
        when(assignmentRepo.findClassByRepresentative(3L)).thenReturn(Optional.of(class1));
        when(appRepo.findById(1L)).thenReturn(Optional.of(app(1L, 4L, "PENDING_FIRST_REVIEW", 1L)));
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile(4L, 1L)));
        when(appRepo.transition(1L, "PENDING_SECOND_REVIEW", null, 1L)).thenReturn(1);
        when(reviewRepo.insert(eq(1L), eq(3L), eq(1), eq(1), eq("APPROVE"), any(), isNull()))
                .thenReturn(11L);
        when(reviewRepo.findById(11L)).thenReturn(Optional.of(record(11L, "APPROVE")));

        ReviewRecord result = service.firstTierReview(3L, 1L,
                new ReviewRequest("APPROVE", "looks good", null));

        assertThat(result.decision()).isEqualTo("APPROVE");
        assertThat(result.reviewTier()).isEqualTo(1);
    }

    @Test
    void firstTierSelfReview_throwsBadRequest() {
        when(assignmentRepo.findClassByRepresentative(3L)).thenReturn(Optional.of(class1));
        when(appRepo.findById(1L)).thenReturn(Optional.of(app(1L, 3L, "PENDING_FIRST_REVIEW", 1L)));

        assertThatThrownBy(() -> service.firstTierReview(3L, 1L,
                new ReviewRequest("APPROVE", null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void firstTierWhenNotRepresentative_throwsBadRequest() {
        when(assignmentRepo.findClassByRepresentative(3L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.firstTierReview(3L, 1L,
                new ReviewRequest("APPROVE", null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void firstTierWrongClass_throwsAccessDenied() {
        when(assignmentRepo.findClassByRepresentative(3L)).thenReturn(Optional.of(class1));
        when(appRepo.findById(1L)).thenReturn(Optional.of(app(1L, 4L, "PENDING_FIRST_REVIEW", 1L)));
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile(4L, 99L)));

        assertThatThrownBy(() -> service.firstTierReview(3L, 1L,
                new ReviewRequest("APPROVE", null, null)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void firstTierWrongStatus_throwsBadRequest() {
        when(assignmentRepo.findClassByRepresentative(3L)).thenReturn(Optional.of(class1));
        when(appRepo.findById(1L)).thenReturn(Optional.of(app(1L, 4L, "PENDING_SECOND_REVIEW", 2L)));
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile(4L, 1L)));

        assertThatThrownBy(() -> service.firstTierReview(3L, 1L,
                new ReviewRequest("APPROVE", null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void firstTierStaleVersion_throwsConflict() {
        when(assignmentRepo.findClassByRepresentative(3L)).thenReturn(Optional.of(class1));
        when(appRepo.findById(1L)).thenReturn(Optional.of(app(1L, 4L, "PENDING_FIRST_REVIEW", 1L)));
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile(4L, 1L)));
        when(appRepo.transition(1L, "PENDING_SECOND_REVIEW", null, 1L)).thenReturn(0);

        assertThatThrownBy(() -> service.firstTierReview(3L, 1L,
                new ReviewRequest("APPROVE", null, null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void firstTierInvalidDecision_throwsBadRequest() {
        when(assignmentRepo.findClassByRepresentative(3L)).thenReturn(Optional.of(class1));
        when(appRepo.findById(1L)).thenReturn(Optional.of(app(1L, 4L, "PENDING_FIRST_REVIEW", 1L)));
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile(4L, 1L)));

        assertThatThrownBy(() -> service.firstTierReview(3L, 1L,
                new ReviewRequest("BANANA", null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void firstTierQueue_excludesOwnApplication() {
        when(assignmentRepo.findClassByRepresentative(3L)).thenReturn(Optional.of(class1));
        when(appRepo.findPendingFirstTierByClass(1L)).thenReturn(List.of(
                app(1L, 3L, "PENDING_FIRST_REVIEW", 1L),
                app(2L, 4L, "PENDING_FIRST_REVIEW", 1L)));

        List<BonusApplication> queue = service.firstTierQueue(3L);

        assertThat(queue).hasSize(1);
        assertThat(queue.get(0).studentId()).isEqualTo(4L);
    }

    // ---- second tier ----

    @Test
    void secondTierConfirm_requiresPoints() {
        when(assignmentRepo.findClassesByAdvisor(2L)).thenReturn(List.of(class1));
        when(appRepo.findById(1L)).thenReturn(Optional.of(app(1L, 4L, "PENDING_SECOND_REVIEW", 2L)));
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile(4L, 1L)));

        assertThatThrownBy(() -> service.secondTierReview(2L, 1L,
                new ReviewRequest("CONFIRM", "approved", null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void secondTierConfirm_withPoints_approves() {
        when(assignmentRepo.findClassesByAdvisor(2L)).thenReturn(List.of(class1));
        when(appRepo.findById(1L)).thenReturn(Optional.of(app(1L, 4L, "PENDING_SECOND_REVIEW", 2L)));
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile(4L, 1L)));
        when(appRepo.transition(1L, "APPROVED", new BigDecimal("10"), 2L)).thenReturn(1);
        when(reviewRepo.insert(eq(1L), eq(2L), eq(1), eq(2), eq("CONFIRM"), any(), eq(new BigDecimal("10"))))
                .thenReturn(12L);
        when(reviewRepo.findById(12L)).thenReturn(Optional.of(
                new ReviewRecord(12L, 1L, 2L, "Advisor", 1, 2, "CONFIRM", "ok", new BigDecimal("10"), LocalDateTime.now())));

        ReviewRecord result = service.secondTierReview(2L, 1L,
                new ReviewRequest("CONFIRM", "approved", new BigDecimal("10")));

        assertThat(result.decision()).isEqualTo("CONFIRM");
        assertThat(result.confirmedPoints()).isEqualByComparingTo("10");
    }

    @Test
    void batchSecondTier_appliesEachItem() {
        when(assignmentRepo.findClassesByAdvisor(2L)).thenReturn(List.of(class1));
        when(appRepo.findById(1L)).thenReturn(Optional.of(app(1L, 4L, "PENDING_SECOND_REVIEW", 2L)));
        when(appRepo.findById(2L)).thenReturn(Optional.of(app(2L, 5L, "PENDING_SECOND_REVIEW", 1L)));
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile(4L, 1L)));
        when(profileRepo.findByUserId(5L)).thenReturn(Optional.of(profile(5L, 1L)));
        when(appRepo.transition(eq(1L), eq("APPROVED"), any(), eq(2L))).thenReturn(1);
        when(appRepo.transition(eq(2L), eq("APPROVED"), any(), eq(1L))).thenReturn(1);
        when(reviewRepo.insert(anyLong(), eq(2L), any(Integer.class), eq(2), eq("CONFIRM"), any(), any()))
                .thenReturn(21L, 22L);
        when(reviewRepo.findById(21L)).thenReturn(Optional.of(
                new ReviewRecord(21L, 1L, 2L, "Advisor", 1, 2, "CONFIRM", "ok", new BigDecimal("5"), LocalDateTime.now())));
        when(reviewRepo.findById(22L)).thenReturn(Optional.of(
                new ReviewRecord(22L, 2L, 2L, "Advisor", 1, 2, "CONFIRM", "ok", new BigDecimal("7"), LocalDateTime.now())));

        var req = new BatchReviewRequest(List.of(
                new BatchReviewItem(1L, "CONFIRM", "ok", new BigDecimal("5")),
                new BatchReviewItem(2L, "CONFIRM", "ok", new BigDecimal("7"))));

        List<ReviewRecord> results = service.batchSecondTierReview(2L, req);

        assertThat(results).hasSize(2);
    }
}
