package com.example.studentevaluation.scoring;

import com.example.studentevaluation.org.AssignmentRepository;
import com.example.studentevaluation.org.ClassInfo;
import com.example.studentevaluation.security.AppUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScoreServiceTest {

    @Mock ScoreRepository repo;
    @Mock AssignmentRepository assignmentRepo;
    @InjectMocks ScoreService service;

    private final ClassInfo class1 = new ClassInfo(1L, 1L, "SE", "Software Engineering", "SE2401", "Class 2401");

    private StudentScore score(long studentId, String no, String total) {
        return new StudentScore(studentId, "Name " + studentId, no, 1L, "Class 2401", 1L,
                null, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal(total), 0);
    }

    private AppUserDetails user(long id, String... roles) {
        return new AppUserDetails(id, "u" + id, "pw", "Name", true, List.of(roles));
    }

    @Test
    void ranking_sortsAndAssignsCompetitionRanks() {
        when(assignmentRepo.findClassesByAdvisor(2L)).thenReturn(List.of(class1));
        when(repo.computeForClasses(List.of(1L), 1L)).thenReturn(new ArrayList<>(List.of(
                score(1L, "S003", "80"),
                score(2L, "S002", "90"),
                score(3L, "S001", "90"))));

        List<StudentScore> result = service.ranking(user(2L, "ADVISOR"), 1L);

        // sorted: S001 (90) rank 1, S002 (90) rank 1 (tie), S003 (80) rank 3
        assertThat(result).extracting(StudentScore::studentNumber)
                .containsExactly("S001", "S002", "S003");
        assertThat(result).extracting(StudentScore::rank).containsExactly(1, 1, 3);
    }

    @Test
    void ranking_whenNotAdvisorOrAdmin_throwsAccessDenied() {
        when(assignmentRepo.findClassesByAdvisor(4L)).thenReturn(List.of());
        assertThatThrownBy(() -> service.ranking(user(4L, "STUDENT"), 1L))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void ranking_whenAdmin_computesAll() {
        when(repo.computeAll(1L)).thenReturn(new ArrayList<>(List.of(score(1L, "S001", "90"))));
        List<StudentScore> result = service.ranking(user(1L, "ADMINISTRATOR"), 1L);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).rank()).isEqualTo(1);
    }
}
