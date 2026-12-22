package com.example.studentevaluation.application;

import com.example.studentevaluation.application.dto.CreateApplicationRequest;
import com.example.studentevaluation.application.dto.UpdateApplicationRequest;
import com.example.studentevaluation.category.CategoryRepository;
import com.example.studentevaluation.category.ScoringRule;
import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.ConflictException;
import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.org.StudentProfileInfo;
import com.example.studentevaluation.org.StudentProfileRepository;
import com.example.studentevaluation.period.EvaluationPeriod;
import com.example.studentevaluation.period.PeriodRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock ApplicationRepository repo;
    @Mock ApplicationEventRepository eventRepo;
    @Mock StudentProfileRepository profileRepo;
    @Mock CategoryRepository categoryRepo;
    @Mock PeriodRepository periodRepo;
    @InjectMocks ApplicationService service;

    private final StudentProfileInfo profile =
            new StudentProfileInfo(4L, "student", "Student Li", "S2002", 1L, "SE2401", "Class 2401");

    private final ScoringRule activeRule =
            new ScoringRule(1L, 1L, "Academic", "Academic Excellence Award", new BigDecimal("10"), true);

    private final EvaluationPeriod openPeriod =
            new EvaluationPeriod(1L, "2026 Fall", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 15), "OPEN");

    private BonusApplication app(long id, long studentId, String status, long version) {
        return new BonusApplication(id, studentId, "Student Li", "S2002", 1L, "2026 Fall",
                1L, "Academic Excellence Award", "Academic", "Title", "Desc",
                new BigDecimal("10"), null, status, 1, version, null, null, null);
    }

    private CreateApplicationRequest createReq() {
        return new CreateApplicationRequest(1L, 1L, "Title", "Desc", new BigDecimal("10"));
    }

    @Test
    void create_whenValid_returnsCreatedApplication() {
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile));
        when(periodRepo.findById(1L)).thenReturn(Optional.of(openPeriod));
        when(categoryRepo.findRuleById(1L)).thenReturn(Optional.of(activeRule));
        when(repo.insert(anyLong(), anyLong(), anyLong(), anyString(), anyString(), any()))
                .thenReturn(9L);
        when(repo.findById(9L)).thenReturn(Optional.of(app(9L, 4L, "DRAFT", 0L)));

        BonusApplication result = service.create(4L, createReq());

        assertThat(result.id()).isEqualTo(9L);
        assertThat(result.status()).isEqualTo("DRAFT");
    }

    @Test
    void create_whenNoProfile_throwsBadRequest() {
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(4L, createReq()))
                .isInstanceOf(BadRequestException.class);
        verify(repo, never()).insert(anyLong(), anyLong(), anyLong(), anyString(), anyString(), any());
    }

    @Test
    void create_whenPeriodClosed_throwsBadRequest() {
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile));
        when(periodRepo.findById(1L)).thenReturn(Optional.of(
                new EvaluationPeriod(1L, "Closed", LocalDate.now(), LocalDate.now(), "CLOSED")));
        assertThatThrownBy(() -> service.create(4L, createReq()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void create_whenRuleInactive_throwsBadRequest() {
        when(profileRepo.findByUserId(4L)).thenReturn(Optional.of(profile));
        when(periodRepo.findById(1L)).thenReturn(Optional.of(openPeriod));
        when(categoryRepo.findRuleById(1L)).thenReturn(Optional.of(
                new ScoringRule(1L, 1L, "Academic", "Inactive", new BigDecimal("10"), false)));
        assertThatThrownBy(() -> service.create(4L, createReq()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void update_whenNotEditable_throwsBadRequest() {
        when(repo.findById(5L)).thenReturn(Optional.of(app(5L, 4L, "PENDING_FIRST_REVIEW", 1L)));
        var req = new UpdateApplicationRequest(1L, "New", "Desc", new BigDecimal("10"));
        assertThatThrownBy(() -> service.update(5L, 4L, req))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void update_whenStaleVersion_throwsConflict() {
        when(repo.findById(5L)).thenReturn(Optional.of(app(5L, 4L, "DRAFT", 1L)));
        when(categoryRepo.findRuleById(1L)).thenReturn(Optional.of(activeRule));
        when(repo.updateContent(eq(5L), any(), any(), any(), any(), eq(1L))).thenReturn(0);
        var req = new UpdateApplicationRequest(1L, "New", "Desc", new BigDecimal("10"));
        assertThatThrownBy(() -> service.update(5L, 4L, req))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void submit_whenDraft_transitionsToPendingFirstReview() {
        when(repo.findById(5L)).thenReturn(
                Optional.of(app(5L, 4L, "DRAFT", 1L)),
                Optional.of(app(5L, 4L, "PENDING_FIRST_REVIEW", 2L)));
        when(repo.submit(5L, 1L)).thenReturn(1);

        BonusApplication result = service.submit(5L, 4L);

        assertThat(result.status()).isEqualTo("PENDING_FIRST_REVIEW");
        verify(eventRepo).insert(5L, 4L, "SUBMITTED", 1);
    }

    @Test
    void submit_whenAlreadyPending_throwsBadRequest() {
        when(repo.findById(5L)).thenReturn(Optional.of(app(5L, 4L, "PENDING_SECOND_REVIEW", 2L)));
        assertThatThrownBy(() -> service.submit(5L, 4L))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void submit_whenReturned_resubmits() {
        when(repo.findById(5L)).thenReturn(
                Optional.of(app(5L, 4L, "RETURNED_TO_STUDENT", 3L)),
                Optional.of(app(5L, 4L, "PENDING_FIRST_REVIEW", 4L)));
        when(repo.resubmit(5L, 3L)).thenReturn(1);

        BonusApplication result = service.submit(5L, 4L);

        assertThat(result.status()).isEqualTo("PENDING_FIRST_REVIEW");
        verify(repo).resubmit(5L, 3L);
        verify(eventRepo).insert(5L, 4L, "RESUBMITTED", 2);
    }

    @Test
    void delete_whenNotDraft_throwsBadRequest() {
        when(repo.findById(5L)).thenReturn(Optional.of(app(5L, 4L, "APPROVED", 5L)));
        assertThatThrownBy(() -> service.delete(5L, 4L))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getMine_whenNotOwner_throwsNotFound() {
        when(repo.findById(5L)).thenReturn(Optional.of(app(5L, 99L, "DRAFT", 0L)));
        assertThatThrownBy(() -> service.getMine(5L, 4L))
                .isInstanceOf(NotFoundException.class);
    }
}
