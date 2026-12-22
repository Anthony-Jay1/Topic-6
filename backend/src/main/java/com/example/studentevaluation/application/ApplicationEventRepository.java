package com.example.studentevaluation.application;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Data-access object for the immutable {@code application_events} table. */
@Repository
public class ApplicationEventRepository {

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert insert;

    private static final String SELECT =
            "SELECT e.id, e.application_id, e.actor_id, u.full_name AS actor_name, " +
                    "e.action, e.revision_no, e.occurred_at " +
                    "FROM application_events e JOIN users u ON u.id = e.actor_id ";

    private static final RowMapper<ApplicationEvent> MAPPER = (rs, rowNum) -> new ApplicationEvent(
            rs.getLong("id"),
            rs.getLong("application_id"),
            rs.getLong("actor_id"),
            rs.getString("actor_name"),
            rs.getString("action"),
            rs.getInt("revision_no"),
            rs.getObject("occurred_at", LocalDateTime.class));

    public ApplicationEventRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.insert = new SimpleJdbcInsert(jdbc)
                .withTableName("application_events")
                .usingColumns("application_id", "actor_id", "action", "revision_no")
                .usingGeneratedKeyColumns("id");
    }

    public Long insert(Long applicationId, Long actorId, String action, int revisionNo) {
        Map<String, Object> params = new HashMap<>();
        params.put("application_id", applicationId);
        params.put("actor_id", actorId);
        params.put("action", action);
        params.put("revision_no", revisionNo);
        return insert.executeAndReturnKey(params).longValue();
    }

    public List<ApplicationEvent> findByApplication(Long applicationId) {
        return jdbc.query(SELECT + "WHERE e.application_id = ? ORDER BY e.occurred_at, e.id",
                MAPPER, applicationId);
    }
}
