package com.example.studentevaluation.org;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Data-access object for representative and advisor assignments. */
@Repository
public class AssignmentRepository {

    private final JdbcTemplate jdbc;

    private static final RowMapper<RepresentativeAssignment> REP_MAPPER = (rs, rowNum) ->
            new RepresentativeAssignment(
                    rs.getLong("user_id"), rs.getString("username"), rs.getString("full_name"),
                    rs.getLong("class_id"), rs.getString("class_code"), rs.getString("class_name"));

    private static final RowMapper<AdvisorAssignment> ADVISOR_MAPPER = (rs, rowNum) ->
            new AdvisorAssignment(
                    rs.getLong("user_id"), rs.getString("username"), rs.getString("full_name"),
                    rs.getLong("class_id"), rs.getString("class_code"), rs.getString("class_name"));

    private static final String REP_SELECT =
            "SELECT ra.representative_id AS user_id, u.username, u.full_name, ra.class_id, " +
                    "c.code AS class_code, c.name AS class_name " +
                    "FROM representative_assignments ra " +
                    "JOIN users u ON u.id = ra.representative_id " +
                    "JOIN classes c ON c.id = ra.class_id ";

    private static final String ADVISOR_SELECT =
            "SELECT aa.advisor_id AS user_id, u.username, u.full_name, aa.class_id, " +
                    "c.code AS class_code, c.name AS class_name " +
                    "FROM advisor_assignments aa " +
                    "JOIN users u ON u.id = aa.advisor_id " +
                    "JOIN classes c ON c.id = aa.class_id ";

    public AssignmentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ---- representative ----

    public List<RepresentativeAssignment> findAllRepresentatives() {
        return jdbc.query(REP_SELECT + "ORDER BY ra.class_id", REP_MAPPER);
    }

    public int insertRepresentative(Long userId, Long classId) {
        return jdbc.update(
                "INSERT INTO representative_assignments (representative_id, class_id) VALUES (?, ?)",
                userId, classId);
    }

    public int deleteRepresentative(Long userId) {
        return jdbc.update("DELETE FROM representative_assignments WHERE representative_id = ?", userId);
    }

    public Optional<ClassInfo> findClassByRepresentative(Long userId) {
        return jdbc.query(
                "SELECT c.id, c.major_id, m.code AS major_code, m.name AS major_name, c.code, c.name " +
                        "FROM classes c JOIN majors m ON m.id = c.major_id " +
                        "JOIN representative_assignments ra ON ra.class_id = c.id " +
                        "WHERE ra.representative_id = ?",
                (rs, rowNum) -> new ClassInfo(
                        rs.getLong("id"), rs.getLong("major_id"),
                        rs.getString("major_code"), rs.getString("major_name"),
                        rs.getString("code"), rs.getString("name")),
                userId).stream().findFirst();
    }

    // ---- advisor ----

    public List<AdvisorAssignment> findAllAdvisors() {
        return jdbc.query(ADVISOR_SELECT + "ORDER BY aa.advisor_id, aa.class_id", ADVISOR_MAPPER);
    }

    public int insertAdvisor(Long advisorId, Long classId) {
        return jdbc.update(
                "INSERT INTO advisor_assignments (advisor_id, class_id) VALUES (?, ?)",
                advisorId, classId);
    }

    public int deleteAdvisor(Long advisorId, Long classId) {
        return jdbc.update(
                "DELETE FROM advisor_assignments WHERE advisor_id = ? AND class_id = ?",
                advisorId, classId);
    }

    public List<ClassInfo> findClassesByAdvisor(Long advisorId) {
        return jdbc.query(
                "SELECT c.id, c.major_id, m.code AS major_code, m.name AS major_name, c.code, c.name " +
                        "FROM classes c JOIN majors m ON m.id = c.major_id " +
                        "JOIN advisor_assignments aa ON aa.class_id = c.id " +
                        "WHERE aa.advisor_id = ? ORDER BY c.id",
                (rs, rowNum) -> new ClassInfo(
                        rs.getLong("id"), rs.getLong("major_id"),
                        rs.getString("major_code"), rs.getString("major_name"),
                        rs.getString("code"), rs.getString("name")),
                advisorId);
    }

    public boolean userHasRole(Long userId, String roleCode) {
        Integer c = jdbc.queryForObject(
                "SELECT COUNT(*) FROM user_roles ur JOIN roles r ON r.id = ur.role_id " +
                        "WHERE ur.user_id = ? AND r.code = ?",
                Integer.class, userId, roleCode);
        return c != null && c > 0;
    }
}
