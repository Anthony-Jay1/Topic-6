package com.example.studentevaluation.deduction;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Data-access object for {@code deduction_records}. */
@Repository
public class DeductionRepository {

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert insert;

    private static final String SELECT =
            "SELECT d.id, d.student_id, u.full_name AS student_name, sp.student_number, " +
                    "sp.class_id, c.name AS class_name, d.period_id, d.category_id, " +
                    "ec.name AS category_name, d.reason, d.points, d.status, d.entered_by, " +
                    "eu.full_name AS entered_by_name, d.confirmed_by, cu.full_name AS confirmed_by_name, " +
                    "d.created_at, d.confirmed_at " +
                    "FROM deduction_records d " +
                    "JOIN student_profiles sp ON sp.user_id = d.student_id " +
                    "JOIN users u ON u.id = d.student_id " +
                    "JOIN classes c ON c.id = sp.class_id " +
                    "JOIN evaluation_categories ec ON ec.id = d.category_id " +
                    "JOIN users eu ON eu.id = d.entered_by " +
                    "LEFT JOIN users cu ON cu.id = d.confirmed_by ";

    private static final RowMapper<DeductionRecord> MAPPER = (rs, rowNum) -> new DeductionRecord(
            rs.getLong("id"),
            rs.getLong("student_id"),
            rs.getString("student_name"),
            rs.getString("student_number"),
            rs.getLong("class_id"),
            rs.getString("class_name"),
            rs.getLong("period_id"),
            rs.getLong("category_id"),
            rs.getString("category_name"),
            rs.getString("reason"),
            rs.getBigDecimal("points"),
            rs.getString("status"),
            rs.getLong("entered_by"),
            rs.getString("entered_by_name"),
            rs.getObject("confirmed_by") == null ? null : rs.getLong("confirmed_by"),
            rs.getString("confirmed_by_name"),
            rs.getObject("created_at", LocalDateTime.class),
            rs.getObject("confirmed_at", LocalDateTime.class));

    public DeductionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.insert = new SimpleJdbcInsert(jdbc)
                .withTableName("deduction_records")
                .usingColumns("student_id", "period_id", "category_id", "reason", "points", "entered_by")
                .usingGeneratedKeyColumns("id");
    }

    public DeductionRecord insert(Long studentId, Long periodId, Long categoryId,
                                  String reason, BigDecimal points, Long enteredBy) {
        Map<String, Object> params = new HashMap<>();
        params.put("student_id", studentId);
        params.put("period_id", periodId);
        params.put("category_id", categoryId);
        params.put("reason", reason);
        params.put("points", points);
        params.put("entered_by", enteredBy);
        long id = insert.executeAndReturnKey(params).longValue();
        return findById(id).orElseThrow();
    }

    public Optional<DeductionRecord> findById(Long id) {
        return jdbc.query(SELECT + "WHERE d.id = ?", MAPPER, id).stream().findFirst();
    }

    /**
     * Transition a deduction out of PENDING_CONFIRMATION. The {@code WHERE status = ...}
     * guard makes this an atomic state transition: concurrent confirmations return 0.
     */
    public int decide(Long id, String newStatus, Long confirmedBy) {
        return jdbc.update(
                "UPDATE deduction_records SET status = ?, confirmed_by = ?, confirmed_at = CURRENT_TIMESTAMP " +
                        "WHERE id = ? AND status = 'PENDING_CONFIRMATION'",
                newStatus, confirmedBy, id);
    }

    public List<DeductionRecord> findForClasses(List<Long> classIds, String status, Long periodId) {
        if (classIds == null || classIds.isEmpty()) {
            return List.of();
        }
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE sp.class_id IN (")
                .append(String.join(",", Collections.nCopies(classIds.size(), "?"))).append(")");
        List<Object> args = new ArrayList<>(classIds);
        appendFilters(sql, args, status, periodId);
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public List<DeductionRecord> findAll(String status, Long periodId) {
        StringBuilder sql = new StringBuilder(SELECT);
        List<Object> args = new ArrayList<>();
        if (status != null || periodId != null) {
            sql.append("WHERE 1=1");
        }
        appendFilters(sql, args, status, periodId);
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public List<DeductionRecord> findByStudent(Long studentId) {
        return jdbc.query(SELECT + "WHERE d.student_id = ? ORDER BY d.created_at DESC",
                MAPPER, studentId);
    }

    private void appendFilters(StringBuilder sql, List<Object> args, String status, Long periodId) {
        if (status != null) {
            sql.append(" AND d.status = ?");
            args.add(status);
        }
        if (periodId != null) {
            sql.append(" AND d.period_id = ?");
            args.add(periodId);
        }
        sql.append(" ORDER BY d.created_at DESC, d.id DESC");
    }
}
