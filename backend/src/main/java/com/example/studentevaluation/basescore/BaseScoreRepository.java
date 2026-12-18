package com.example.studentevaluation.basescore;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Data-access object for {@code base_scores}. */
@Repository
public class BaseScoreRepository {

    private final JdbcTemplate jdbc;

    private static final String SELECT =
            "SELECT bs.id, bs.student_id, u.full_name AS student_name, sp.student_number, " +
                    "sp.class_id, c.name AS class_name, bs.period_id, bs.score, " +
                    "bs.entered_by, eu.full_name AS entered_by_name, bs.updated_at " +
                    "FROM base_scores bs " +
                    "JOIN student_profiles sp ON sp.user_id = bs.student_id " +
                    "JOIN users u ON u.id = bs.student_id " +
                    "JOIN classes c ON c.id = sp.class_id " +
                    "JOIN users eu ON eu.id = bs.entered_by ";

    private static final RowMapper<BaseScore> MAPPER = (rs, rowNum) -> new BaseScore(
            rs.getLong("id"),
            rs.getLong("student_id"),
            rs.getString("student_name"),
            rs.getString("student_number"),
            rs.getLong("class_id"),
            rs.getString("class_name"),
            rs.getLong("period_id"),
            rs.getBigDecimal("score"),
            rs.getLong("entered_by"),
            rs.getString("entered_by_name"),
            rs.getObject("updated_at", LocalDateTime.class));

    public BaseScoreRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Insert or update the single base score for a (student, period) pair.
     * Update-first with an insert-on-miss avoids a race while keeping the code
     * portable across MySQL versions (no ON DUPLICATE KEY UPDATE syntax).
     */
    public void upsert(Long studentId, Long periodId, BigDecimal score, Long enteredBy) {
        int updated = jdbc.update(
                "UPDATE base_scores SET score = ?, entered_by = ? WHERE student_id = ? AND period_id = ?",
                score, enteredBy, studentId, periodId);
        if (updated == 0) {
            try {
                jdbc.update(
                        "INSERT INTO base_scores (student_id, period_id, score, entered_by) VALUES (?, ?, ?, ?)",
                        studentId, periodId, score, enteredBy);
            } catch (DuplicateKeyException e) {
                // another request inserted concurrently — update instead
                jdbc.update(
                        "UPDATE base_scores SET score = ?, entered_by = ? WHERE student_id = ? AND period_id = ?",
                        score, enteredBy, studentId, periodId);
            }
        }
    }

    public Optional<BaseScore> findOne(Long studentId, Long periodId) {
        return jdbc.query(SELECT + "WHERE bs.student_id = ? AND bs.period_id = ?",
                MAPPER, studentId, periodId).stream().findFirst();
    }

    public List<BaseScore> findByStudent(Long studentId) {
        return jdbc.query(SELECT + "WHERE bs.student_id = ? ORDER BY bs.period_id",
                MAPPER, studentId);
    }

    public List<BaseScore> findForClasses(List<Long> classIds, Long periodId) {
        if (classIds == null || classIds.isEmpty()) {
            return List.of();
        }
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE sp.class_id IN (")
                .append(String.join(",", Collections.nCopies(classIds.size(), "?"))).append(")");
        List<Object> args = new ArrayList<>(classIds);
        if (periodId != null) {
            sql.append(" AND bs.period_id = ?");
            args.add(periodId);
        }
        sql.append(" ORDER BY sp.class_id, sp.student_number");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public List<BaseScore> findAll(Long periodId) {
        StringBuilder sql = new StringBuilder(SELECT);
        List<Object> args = new ArrayList<>();
        if (periodId != null) {
            sql.append("WHERE bs.period_id = ?");
            args.add(periodId);
        }
        sql.append(" ORDER BY sp.class_id, sp.student_number");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }
}
