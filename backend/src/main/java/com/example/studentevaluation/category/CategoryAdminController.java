package com.example.studentevaluation.category;

import com.example.studentevaluation.category.dto.CategoryRequest;
import com.example.studentevaluation.category.dto.RuleRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Administrator endpoints for evaluation categories and scoring rules. */
@RestController
@RequestMapping("/api/admin")
public class CategoryAdminController {

    private final CategoryService service;

    public CategoryAdminController(CategoryService service) {
        this.service = service;
    }

    // ---- categories ----

    @GetMapping("/categories")
    public List<EvaluationCategory> listCategories() {
        return service.listCategories();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public EvaluationCategory createCategory(@Valid @RequestBody CategoryRequest request) {
        return service.createCategory(request.code(), request.name(), request.description(), request.active(), request.maxScore());
    }

    @PutMapping("/categories/{id}")
    public EvaluationCategory updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return service.updateCategory(id, request.code(), request.name(), request.description(), request.active(), request.maxScore());
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) {
        service.deleteCategory(id);
    }

    // ---- rules ----

    @GetMapping("/rules")
    public List<ScoringRule> listRules() {
        return service.listRules();
    }

    @PostMapping("/rules")
    @ResponseStatus(HttpStatus.CREATED)
    public ScoringRule createRule(@Valid @RequestBody RuleRequest request) {
        return service.createRule(request.categoryId(), request.name(), request.defaultPoints(), request.active());
    }

    @PutMapping("/rules/{id}")
    public ScoringRule updateRule(@PathVariable Long id, @Valid @RequestBody RuleRequest request) {
        return service.updateRule(id, request.categoryId(), request.name(), request.defaultPoints(), request.active());
    }

    @DeleteMapping("/rules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRule(@PathVariable Long id) {
        service.deleteRule(id);
    }
}
