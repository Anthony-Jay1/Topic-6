package com.example.studentevaluation.deduction;

import com.example.studentevaluation.deduction.dto.DeductionDecisionRequest;
import com.example.studentevaluation.deduction.dto.DeductionRequest;
import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.org.AssignmentRepository;
import com.example.studentevaluation.org.ClassInfo;
import com.example.studentevaluation.org.StudentProfileRepository;
import com.example.studentevaluation.security.AppUserDetails;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for {@link DeductionService}: authorisation and the confirm/reject state machine. */
@ExtendWith(MockitoExtension.class)
class DeductionServiceTest {

    @Mock DeductionRepository repo;
    @Mock AssignmentRepository assignmentRepo;
    @Mock StudentProfileRepository profileRepo;
    @InjectMocks DeductionService service;

    private final ClassInfo class1 =
            new ClassInfo(1L, 1L, "SE", "Software Engineering", "SE2401", "Class 2401");

    private final DeductionRequest request =
            new DeductionRequest(10L, 1L, 1L, "Late", new BigDecimal("5"));

    private AppUserDetails user(long id, String... roles) {
        return new AppUserDetails(id, "u" + id, "pw", "Name", true, List.of(roles));
    }

    private DeductionRecord rec(long id, long studentId, String status) {
        return new DeductionRecord(id, studentId, "Name " + studentId, "S" + studentId,
                1L, "Class 2401", 1L, 1L, "Discipline", "Late",
                new BigDecimal("5"), status, 2L, "Advisor", null, null,
                LocalDateTime.now(), null);
    }

    @Test
    void create_asAdmin_insertsDeduction() {
        when(repo.insert(10L, 1L, 1L, "Late", new BigDecimal("5"), 1L))
                .thenReturn(rec(9L, 10L, "PENDING_CONFIRMATION"));

        DeductionRecord result = service.create(user(1L, "ADMINISTRATOR"), request);

        assertThat(result.status()).isEqualTo("PENDING_CONFIRMATION");
        verify(profileRepo, never()).findClassByStudent(10L);
    }

    @Test
    void create_asAdvisorOfStudentsClass_insertsDeduction() {
        when(profileRepo.findClassByStudent(10L)).thenReturn(Optional.of(class1));
        when(assignmentRepo.findClassesByAdvisor(2L)).thenReturn(List.of(class1));
        when(repo.insert(10L, 1L, 1L, "Late", new BigDecimal("5"), 2L))
                .thenReturn(rec(9L, 10L, "PENDING_CONFIRMATION"));

        DeductionRecord result = service.create(user(2L, "ADVISOR"), request);

        assertThat(result.id()).isEqualTo(9L);
    }

    @Test
    void create_asAdvisorOfOtherClass_throwsAccessDenied() {
        when(profileRepo.findClassByStudent(10L)).thenReturn(Optional.of(class1));
        when(assignmentRepo.findClassesByAdvisor(2L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.create(user(2L, "ADVISOR"), request))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void decide_confirm_transitionsToConfirmed() {
        when(repo.findById(5L)).thenReturn(Optional.of(rec(5L, 10L, "PENDING_CONFIRMATION")));
        when(repo.decide(5L, "CONFIRMED", 1L)).thenReturn(1);
        when(repo.findById(5L)).thenReturn(Optional.of(rec(5L, 10L, "CONFIRMED")));

        DeductionRecord result = service.decide(user(1L, "ADMINISTRATOR"), 5L,
                new DeductionDecisionRequest("confirm"));

        assertThat(result.status()).isEqualTo("CONFIRMED");
    }

    @Test
    void decide_unknownWord_throwsBadRequest() {
        when(repo.findById(5L)).thenReturn(Optional.of(rec(5L, 10L, "PENDING_CONFIRMATION")));

        assertThatThrownBy(() -> service.decide(user(1L, "ADMINISTRATOR"), 5L,
                new DeductionDecisionRequest("maybe")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void decide_whenAlreadyDecided_throwsBadRequest() {
        when(repo.findById(5L)).thenReturn(Optional.of(rec(5L, 10L, "PENDING_CONFIRMATION")));
        when(repo.decide(5L, "CONFIRMED", 1L)).thenReturn(0);

        assertThatThrownBy(() -> service.decide(user(1L, "ADMINISTRATOR"), 5L,
                new DeductionDecisionRequest("confirm")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void list_asAdmin_usesFindAll() {
        when(repo.findAll("CONFIRMED", 1L)).thenReturn(List.of(rec(5L, 10L, "CONFIRMED")));

        List<DeductionRecord> result = service.list(user(1L, "ADMINISTRATOR"), "CONFIRMED", 1L);

        assertThat(result).hasSize(1);
        verify(repo).findAll("CONFIRMED", 1L);
    }

    @Test
    void list_asAdvisor_usesFindForClasses() {
        when(assignmentRepo.findClassesByAdvisor(2L)).thenReturn(List.of(class1));
        when(repo.findForClasses(List.of(1L), null, null)).thenReturn(List.of(rec(5L, 10L, "CONFIRMED")));

        List<DeductionRecord> result = service.list(user(2L, "ADVISOR"), null, null);

        assertThat(result).hasSize(1);
        verify(repo).findForClasses(List.of(1L), null, null);
    }
}
