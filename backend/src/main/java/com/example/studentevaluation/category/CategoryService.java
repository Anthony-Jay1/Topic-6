package com.example.studentevaluation.category;

import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/** Business logic for evaluation categories and scoring rules. */
@Service
public class CategoryService {

    private final CategoryRepository repo;

    public CategoryService(CategoryRepository repo) {
        this.repo = repo;
    }

    // ---- categories ----

    public List<EvaluationCategory> listCategories() {
        return repo.findAll();
    }

    @Transactional
    public EvaluationCategory createCategory(String code, String name, String description,
                                             boolean active, BigDecimal maxScore) {
        Long id = repo.insertCategory(code, name, description, active, maxScore);
        return repo.findById(id).orElseThrow();
    }

    @Transactional
    public EvaluationCategory updateCategory(Long id, String code, String name, String description,
                                             boolean active, BigDecimal maxScore) {
        requireCategory(id);
        repo.updateCategory(id, code, name, description, active, maxScore);
        return repo.findById(id).orElseThrow();
    }

    @Transactional
    public void deleteCategory(Long id) {
        requireCategory(id);
        if (repo.countRules(id) > 0) {
            throw new BadRequestException("Cannot delete category: it still has scoring rules.");
        }
        repo.deleteCategory(id);
    }

    // ---- rules ----

    public List<ScoringRule> listRules() {
        return repo.findAllRules();
    }

    @Transactional
    public ScoringRule createRule(Long categoryId, String name, BigDecimal defaultPoints, boolean active) {
        requireCategory(categoryId);
        Long id = repo.insertRule(categoryId, name, defaultPoints, active);
        return repo.findRuleById(id).orElseThrow();
    }

    @Transactional
    public ScoringRule updateRule(Long id, Long categoryId, String name, BigDecimal defaultPoints, boolean active) {
        requireRule(id);
        requireCategory(categoryId);
        repo.updateRule(id, categoryId, name, defaultPoints, active);
        return repo.findRuleById(id).orElseThrow();
    }

    @Transactional
    public void deleteRule(Long id) {
        requireRule(id);
        if (repo.countApplications(id) > 0) {
            throw new BadRequestException("Cannot delete rule: applications reference it.");
        }
        repo.deleteRule(id);
    }

    // ---- read endpoints for students ----

    public List<EvaluationCategory> listActiveCategories() {
        return repo.findActive();
    }

    public List<ScoringRule> listActiveRules(Long categoryId) {
        requireCategory(categoryId);
        return repo.findActiveRulesByCategory(categoryId);
    }

    private void requireCategory(Long id) {
        repo.findById(id).orElseThrow(() -> new NotFoundException("Category not found: " + id));
    }

    private void requireRule(Long id) {
        repo.findRuleById(id).orElseThrow(() -> new NotFoundException("Scoring rule not found: " + id));
    }
}
