package com.example.studentevaluation.category;

import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for {@link CategoryService}: guard rules around categories and scoring rules. */
@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock CategoryRepository repo;
    @InjectMocks CategoryService service;

    private final EvaluationCategory category =
            new EvaluationCategory(1L, "DISC", "Discipline", "Conduct", true, new BigDecimal("10.00"));
    private final ScoringRule rule =
            new ScoringRule(7L, 1L, "Discipline", "Late", new BigDecimal("5"), true);

    @Test
    void createCategory_returnsInsertedRow() {
        when(repo.insertCategory("DISC", "Discipline", "Conduct", true, new BigDecimal("10.00"))).thenReturn(1L);
        when(repo.findById(1L)).thenReturn(Optional.of(category));

        EvaluationCategory result = service.createCategory("DISC", "Discipline", "Conduct", true, new BigDecimal("10.00"));

        assertThat(result).isEqualTo(category);
    }

    @Test
    void createCategory_withNullCap_insertsNullMaxScore() {
        when(repo.insertCategory("DISC", "Discipline", "Conduct", true, null)).thenReturn(1L);
        when(repo.findById(1L)).thenReturn(Optional.of(
                new EvaluationCategory(1L, "DISC", "Discipline", "Conduct", true, null)));

        EvaluationCategory result = service.createCategory("DISC", "Discipline", "Conduct", true, null);

        assertThat(result.maxScore()).isNull();
    }

    @Test
    void updateCategory_whenMissing_throwsNotFound() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateCategory(99L, "X", "X", "X", true, null))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteCategory_whenRulesExist_throwsBadRequest() {
        when(repo.findById(1L)).thenReturn(Optional.of(category));
        when(repo.countRules(1L)).thenReturn(2);

        assertThatThrownBy(() -> service.deleteCategory(1L))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void deleteCategory_whenNoRules_deletes() {
        when(repo.findById(1L)).thenReturn(Optional.of(category));
        when(repo.countRules(1L)).thenReturn(0);

        service.deleteCategory(1L);

        verify(repo).deleteCategory(1L);
    }

    @Test
    void deleteRule_whenApplicationsReferenceIt_throwsBadRequest() {
        when(repo.findRuleById(7L)).thenReturn(Optional.of(rule));
        when(repo.countApplications(7L)).thenReturn(3);

        assertThatThrownBy(() -> service.deleteRule(7L))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void listActiveRules_whenCategoryMissing_throwsNotFound() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listActiveRules(99L))
                .isInstanceOf(NotFoundException.class);
    }
}
