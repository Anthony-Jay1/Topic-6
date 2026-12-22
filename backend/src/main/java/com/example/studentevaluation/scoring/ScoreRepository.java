package com.example.studentevaluation.scoring;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Aggregates each student's base score, approved bonus points and confirmed
 * deductions into one total. The heavy lifting happens in SQL so ranking an
 * entire class stays a single query.
 *
 * <p>CR-6A: approved bonus points are aggregated per category and each category
 * is capped by its optional {@code evaluation_categories.max_score}. A NULL cap
 * means "uncapped" (handled with {@code COALESCE(max_score, raw)}), and the raw
 * uncapped sum is returned alongside the effective (capped) sum.</p>
 */
@Repository
public class ScoreRepository {

    private final JdbcTemplate jdbc;

    private static final String SELECT =
            "SELECT sp.user_id AS student_id, u.full_name AS student_name, sp.student_number, " +
                    "sp.class_id, c.name AS class_name, ? AS period_id, " +
                    "b.score AS base_score, " +
                    "COALESCE(ap.bonus, 0) AS bonus_points, " +
                    "COALESCE(ap.raw_bonus, 0) AS raw_bonus_points, " +
                    "COALESCE(dd.deduction, 0) AS deduction_points " +
                    "FROM student_profiles sp " +
                    "JOIN users u ON u.id = sp.user_id " +
                    "JOIN classes c ON c.id = sp.class_id " +
                    "LEFT JOIN base_scores b ON b.student_id = sp.user_id AND b.period_id = ? " +
                    "LEFT JOIN (" +
                    "  SELECT cs.student_id, " +
                    "         SUM(LEAST(cs.raw, COALESCE(cat.max_score, cs.raw))) AS bonus, " +
                    "         SUM(cs.raw) AS raw_bonus " +
                    "  FROM (" +
                    "    SELECT ba.student_id, sr.category_id, SUM(ba.approved_points) AS raw " +
                    "    FROM bonus_applications ba " +
                    "    JOIN scoring_rules sr ON sr.id = ba.rule_id " +
                    "    WHERE ba.period_id = ? AND ba.status = 'APPROVED' " +
                    "    GROUP BY ba.student_id, sr.category_id" +
                    "  ) cs " +
                    "  JOIN evaluation_categories cat ON cat.id = cs.category_id " +
                    "  GROUP BY cs.student_id" +
                    ") ap ON ap.student_id = sp.user_id " +
                    "LEFT JOIN (SELECT student_id, SUM(points) AS deduction " +
                    "           FROM deduction_records WHERE period_id = ? AND status = 'CONFIRMED' " +
                    "           GROUP BY student_id) dd ON dd.student_id = sp.user_id ";

    private static final RowMapper<StudentScore> MAPPER = (rs, rowNum) -> {
        BigDecimal base = rs.getBigDecimal("base_score");
        BigDecimal bonus = rs.getBigDecimal("bonus_points");
        BigDecimal rawBonus = rs.getBigDecimal("raw_bonus_points");
        BigDecimal deduction = rs.getBigDecimal("deduction_points");
        BigDecimal total = (base == null ? BigDecimal.ZERO : base)
                .add(bonus == null ? BigDecimal.ZERO : bonus)
                .subtract(deduction == null ? BigDecimal.ZERO : deduction);
        return new StudentScore(
                rs.getLong("student_id"),
                rs.getString("student_name"),
                rs.getString("student_number"),
                rs.getLong("class_id"),
                rs.getString("class_name"),
                rs.getLong("period_id"),
                base, bonus, rawBonus, deduction, total, 0);
    };

    public ScoreRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<StudentScore> computeForClasses(List<Long> classIds, Long periodId) {
        if (classIds == null || classIds.isEmpty()) {
            return List.of();
        }
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE sp.class_id IN (")
                .append(String.join(",", Collections.nCopies(classIds.size(), "?"))).append(")");
        List<Object> args = new ArrayList<>();
        args.add(periodId);
        args.add(periodId);
        args.add(periodId);
        args.add(periodId);
        args.addAll(classIds);
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public List<StudentScore> computeAll(Long periodId) {
        return jdbc.query(SELECT, MAPPER, periodId, periodId, periodId, periodId);
    }

    public List<StudentScore> computeForMajor(Long majorId, Long periodId) {
        return jdbc.query(SELECT + "WHERE c.major_id = ?", MAPPER,
                periodId, periodId, periodId, periodId, majorId);
    }

    public Optional<StudentScore> computeForStudent(Long studentId, Long periodId) {
        return jdbc.query(SELECT + "WHERE sp.user_id = ?", MAPPER,
                periodId, periodId, periodId, periodId, studentId).stream().findFirst();
    }
}
