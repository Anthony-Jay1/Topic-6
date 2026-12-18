package com.example.studentevaluation.category;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read endpoints for any authenticated user. Students use these to choose a
 * category and a scoring rule when submitting a bonus-point application.
 * Only active categories/rules are returned.
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    public List<EvaluationCategory> listActiveCategories() {
        return service.listActiveCategories();
    }

    @GetMapping("/{id}/rules")
    public List<ScoringRule> listActiveRules(@PathVariable Long id) {
        return service.listActiveRules(id);
    }
}
