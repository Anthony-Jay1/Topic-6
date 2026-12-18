package com.example.studentevaluation.application;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collections;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Data-access object for the {@code bonus_applications} table. */
@Repository
public class ApplicationRepository {

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert insert;

    private static final String SELECT =
            "SELECT a.id, a.student_id, u.full_name AS student_name, sp.student_number, " +
                    "a.period_id, p.name AS period_name, " +
                    "a.rule_id, sr.name AS rule_name, c.name AS category_name, " +
                    "a.title, a.description, a.requested_points, a.approved_points, " +
                    "a.status, a.revision_no, a.version, a.submitted_at, a.created_at, a.updated_at " +
                    "FROM bonus_applications a " +
                    "JOIN student_profiles sp ON sp.user_id = a.student_id " +
                    "JOIN users u ON u.id = a.student_id " +
                    "JOIN evaluation_periods p ON p.id = a.period_id " +
                    "JOIN scoring_rules sr ON sr.id = a.rule_id " +
                    "JOIN evaluation_categories c ON c.id = sr.category_id ";

    private static final RowMapper<BonusApplication> MAPPER = (rs, rowNum) -> new BonusApplication(
            rs.getLong("id"),
            rs.getLong("student_id"),
            rs.getString("student_name"),
            rs.getString("student_number"),
            rs.getLong("period_id"),
            rs.getString("period_name"),
            rs.getLong("rule_id"),
            rs.getString("rule_name"),
            rs.getString("category_name"),
            rs.getString("title"),
            rs.getString("description"),
            rs.getBigDecimal("requested_points"),
            rs.getBigDecimal("approved_points"),
            rs.getString("status"),
            rs.getInt("revision_no"),
            rs.getLong("version"),
            rs.getObject("submitted_at", LocalDateTime.class),
            rs.getObject("created_at", LocalDateTime.class),
            rs.getObject("updated_at", LocalDateTime.class));

    public ApplicationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.insert = new SimpleJdbcInsert(jdbc)
                .withTableName("bonus_applications")
                .usingColumns("student_id", "period_id", "rule_id", "title", "description",
                        "requested_points")
                .usingGeneratedKeyColumns("id");
    }

    public Optional<BonusApplication> findById(Long id) {
        return jdbc.query(SELECT + "WHERE a.id = ?", MAPPER, id).stream().findFirst();
    }

    public List<BonusApplication> findByStudent(Long studentId) {
        return jdbc.query(SELECT + "WHERE a.student_id = ? ORDER BY a.updated_at DESC, a.id DESC",
                MAPPER, studentId);
    }

    public Long insert(Long studentId, Long periodId, Long ruleId, String title,
                       String description, BigDecimal requestedPoints) {
        Map<String, Object> params = new HashMap<>();
        params.put("student_id", studentId);
        params.put("period_id", periodId);
        params.put("rule_id", ruleId);
        params.put("title", title);
        params.put("description", description);
        params.put("requested_points", requestedPoints);
        return insert.executeAndReturnKey(params).longValue();
    }

    /** Updates editable fields and bumps the optimistic-lock version. Returns rows affected. */
    public int updateContent(Long id, Long ruleId, String title, String description,
                             BigDecimal requestedPoints, long expectedVersion) {
        return jdbc.update(
                "UPDATE bonus_applications SET rule_id = ?, title = ?, description = ?, " +
                        "requested_points = ?, version = version + 1 WHERE id = ? AND version = ?",
                ruleId, title, description, requestedPoints, id, expectedVersion);
    }

    /** DRAFT -> PENDING_FIRST_REVIEW. Returns rows affected. */
    public int submit(Long id, long expectedVersion) {
        return jdbc.update(
                "UPDATE bonus_applications SET status = 'PENDING_FIRST_REVIEW', " +
                        "submitted_at = NOW(), version = version + 1 WHERE id = ? AND version = ?",
                id, expectedVersion);
    }

    /** RETURNED_TO_STUDENT -> PENDING_FIRST_REVIEW with a new revision. Returns rows affected. */
    public int resubmit(Long id, long expectedVersion) {
        return jdbc.update(
                "UPDATE bonus_applications SET status = 'PENDING_FIRST_REVIEW', " +
                        "submitted_at = NOW(), revision_no = revision_no + 1, version = version + 1 " +
                        "WHERE id = ? AND version = ?",
                id, expectedVersion);
    }

    public int delete(Long id) {
        return jdbc.update("DELETE FROM bonus_applications WHERE id = ?", id);
    }

    public List<BonusApplication> findPendingFirstTierByClass(Long classId) {
        return jdbc.query(SELECT + "WHERE sp.class_id = ? AND a.status = 'PENDING_FIRST_REVIEW' ORDER BY a.updated_at, a.id",
                MAPPER, classId);
    }

    public List<BonusApplication> findPendingSecondTierByClasses(List<Long> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", Collections.nCopies(classIds.size(), "?"));
        return jdbc.query(SELECT + "WHERE sp.class_id IN (" + placeholders + ") AND a.status = 'PENDING_SECOND_REVIEW' ORDER BY a.updated_at, a.id",
                MAPPER, classIds.toArray());
    }

    /** Advances the state machine and bumps the version. Returns rows affected. */
    public int transition(Long id, String newStatus, BigDecimal approvedPoints, long expectedVersion) {
        return jdbc.update(
                "UPDATE bonus_applications SET status = ?, approved_points = ?, version = version + 1 " +
                        "WHERE id = ? AND version = ?",
                newStatus, approvedPoints, id, expectedVersion);
    }
}
