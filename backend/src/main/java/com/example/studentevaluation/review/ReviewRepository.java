package com.example.studentevaluation.review;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Data-access object for the immutable {@code review_records} audit table. */
@Repository
public class ReviewRepository {

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert insert;

    private static final String SELECT =
            "SELECT rr.id, rr.application_id, rr.reviewer_id, u.full_name AS reviewer_name, " +
                    "rr.revision_no, rr.review_tier, rr.decision, rr.comments, rr.confirmed_points, rr.reviewed_at " +
                    "FROM review_records rr JOIN users u ON u.id = rr.reviewer_id ";

    private static final RowMapper<ReviewRecord> MAPPER = (rs, rowNum) -> new ReviewRecord(
            rs.getLong("id"),
            rs.getLong("application_id"),
            rs.getLong("reviewer_id"),
            rs.getString("reviewer_name"),
            rs.getInt("revision_no"),
            rs.getInt("review_tier"),
            rs.getString("decision"),
            rs.getString("comments"),
            rs.getBigDecimal("confirmed_points"),
            rs.getObject("reviewed_at", LocalDateTime.class));

    public ReviewRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.insert = new SimpleJdbcInsert(jdbc)
                .withTableName("review_records")
                .usingColumns("application_id", "reviewer_id", "revision_no", "review_tier",
                        "decision", "comments", "confirmed_points")
                .usingGeneratedKeyColumns("id");
    }

    public Long insert(Long applicationId, Long reviewerId, int revisionNo, int reviewTier,
                       String decision, String comments, BigDecimal confirmedPoints) {
        Map<String, Object> params = new HashMap<>();
        params.put("application_id", applicationId);
        params.put("reviewer_id", reviewerId);
        params.put("revision_no", revisionNo);
        params.put("review_tier", reviewTier);
        params.put("decision", decision);
        params.put("comments", comments);
        params.put("confirmed_points", confirmedPoints);
        return insert.executeAndReturnKey(params).longValue();
    }

    public Optional<ReviewRecord> findById(Long id) {
        return jdbc.query(SELECT + "WHERE rr.id = ?", MAPPER, id).stream().findFirst();
    }

    public List<ReviewRecord> findByApplication(Long applicationId) {
        return jdbc.query(SELECT + "WHERE rr.application_id = ? ORDER BY rr.reviewed_at, rr.id",
                MAPPER, applicationId);
    }
}
