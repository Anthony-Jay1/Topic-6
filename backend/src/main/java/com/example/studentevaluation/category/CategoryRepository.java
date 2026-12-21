package com.example.studentevaluation.category;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Data-access object for {@code evaluation_categories} and {@code scoring_rules}. */
@Repository
public class CategoryRepository {

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert categoryInsert;
    private final SimpleJdbcInsert ruleInsert;

    private static final RowMapper<EvaluationCategory> CATEGORY_MAPPER = (rs, rowNum) ->
            new EvaluationCategory(
                    rs.getLong("id"),
                    rs.getString("code"),
                    rs.getString("name"),
                    rs.getString("description"),
                    rs.getBoolean("active"),
                    rs.getBigDecimal("max_score"));

    private static final RowMapper<ScoringRule> RULE_MAPPER = (rs, rowNum) ->
            new ScoringRule(
                    rs.getLong("id"),
                    rs.getLong("category_id"),
                    rs.getString("category_name"),
                    rs.getString("name"),
                    rs.getBigDecimal("default_points"),
                    rs.getBoolean("active"));

    public CategoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.categoryInsert = new SimpleJdbcInsert(jdbc)
                .withTableName("evaluation_categories")
                .usingColumns("code", "name", "description", "active", "max_score")
                .usingGeneratedKeyColumns("id");
        this.ruleInsert = new SimpleJdbcInsert(jdbc)
                .withTableName("scoring_rules")
                .usingColumns("category_id", "name", "default_points", "active")
                .usingGeneratedKeyColumns("id");
    }

    // ---- categories ----

    public List<EvaluationCategory> findAll() {
        return jdbc.query("SELECT id, code, name, description, active, max_score FROM evaluation_categories ORDER BY id",
                CATEGORY_MAPPER);
    }

    public List<EvaluationCategory> findActive() {
        return jdbc.query("SELECT id, code, name, description, active, max_score FROM evaluation_categories WHERE active = TRUE ORDER BY id",
                CATEGORY_MAPPER);
    }

    public Optional<EvaluationCategory> findById(Long id) {
        return jdbc.query("SELECT id, code, name, description, active, max_score FROM evaluation_categories WHERE id = ?",
                CATEGORY_MAPPER, id).stream().findFirst();
    }

    public Long insertCategory(String code, String name, String description, boolean active,
                               BigDecimal maxScore) {
        Map<String, Object> params = new HashMap<>();
        params.put("code", code);
        params.put("name", name);
        params.put("description", description);
        params.put("active", active);
        params.put("max_score", maxScore);
        return categoryInsert.executeAndReturnKey(params).longValue();
    }

    public int updateCategory(Long id, String code, String name, String description, boolean active,
                              BigDecimal maxScore) {
        return jdbc.update(
                "UPDATE evaluation_categories SET code = ?, name = ?, description = ?, active = ?, max_score = ? WHERE id = ?",
                code, name, description, active, maxScore, id);
    }

    public int deleteCategory(Long id) {
        return jdbc.update("DELETE FROM evaluation_categories WHERE id = ?", id);
    }

    public int countRules(Long categoryId) {
        Integer c = jdbc.queryForObject(
                "SELECT COUNT(*) FROM scoring_rules WHERE category_id = ?", Integer.class, categoryId);
        return c == null ? 0 : c;
    }

    // ---- rules ----

    public List<ScoringRule> findAllRules() {
        return jdbc.query(
                "SELECT sr.id, sr.category_id, c.name AS category_name, sr.name, sr.default_points, sr.active " +
                        "FROM scoring_rules sr JOIN evaluation_categories c ON c.id = sr.category_id ORDER BY sr.id",
                RULE_MAPPER);
    }

    public List<ScoringRule> findActiveRulesByCategory(Long categoryId) {
        return jdbc.query(
                "SELECT sr.id, sr.category_id, c.name AS category_name, sr.name, sr.default_points, sr.active " +
                        "FROM scoring_rules sr JOIN evaluation_categories c ON c.id = sr.category_id " +
                        "WHERE sr.category_id = ? AND sr.active = TRUE AND c.active = TRUE ORDER BY sr.id",
                RULE_MAPPER, categoryId);
    }

    public Optional<ScoringRule> findRuleById(Long id) {
        return jdbc.query(
                "SELECT sr.id, sr.category_id, c.name AS category_name, sr.name, sr.default_points, sr.active " +
                        "FROM scoring_rules sr JOIN evaluation_categories c ON c.id = sr.category_id WHERE sr.id = ?",
                RULE_MAPPER, id).stream().findFirst();
    }

    public Long insertRule(Long categoryId, String name, BigDecimal defaultPoints, boolean active) {
        Map<String, Object> params = new HashMap<>();
        params.put("category_id", categoryId);
        params.put("name", name);
        params.put("default_points", defaultPoints);
        params.put("active", active);
        return ruleInsert.executeAndReturnKey(params).longValue();
    }

    public int updateRule(Long id, Long categoryId, String name, BigDecimal defaultPoints, boolean active) {
        return jdbc.update(
                "UPDATE scoring_rules SET category_id = ?, name = ?, default_points = ?, active = ? WHERE id = ?",
                categoryId, name, defaultPoints, active, id);
    }

    public int deleteRule(Long id) {
        return jdbc.update("DELETE FROM scoring_rules WHERE id = ?", id);
    }

    public int countApplications(Long ruleId) {
        Integer c = jdbc.queryForObject(
                "SELECT COUNT(*) FROM bonus_applications WHERE rule_id = ?", Integer.class, ruleId);
        return c == null ? 0 : c;
    }
}
