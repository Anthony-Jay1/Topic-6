package com.example.studentevaluation.period;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Data-access object for the {@code evaluation_periods} table. */
@Repository
public class PeriodRepository {

    private final JdbcTemplate jdbc;

    private static final RowMapper<EvaluationPeriod> MAPPER = (rs, rowNum) -> new EvaluationPeriod(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getObject("start_date", java.time.LocalDate.class),
            rs.getObject("end_date", java.time.LocalDate.class),
            rs.getString("status"));

    public PeriodRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<EvaluationPeriod> findOpen() {
        return jdbc.query(
                "SELECT id, name, start_date, end_date, status FROM evaluation_periods " +
                        "WHERE status = 'OPEN' ORDER BY id",
                MAPPER);
    }

    public Optional<EvaluationPeriod> findById(Long id) {
        return jdbc.query(
                "SELECT id, name, start_date, end_date, status FROM evaluation_periods WHERE id = ?",
                MAPPER, id).stream().findFirst();
    }
}
