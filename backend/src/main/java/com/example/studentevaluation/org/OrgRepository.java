package com.example.studentevaluation.org;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data-access object for the {@code majors} and {@code classes} tables.
 * All queries use parameterised {@code ?} placeholders (no string concatenation),
 * which protects against SQL injection.
 */
@Repository
public class OrgRepository {

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert majorInsert;
    private final SimpleJdbcInsert classInsert;

    private static final RowMapper<Major> MAJOR_MAPPER =
            (rs, rowNum) -> new Major(
                    rs.getLong("id"),
                    rs.getString("code"),
                    rs.getString("name"));

    private static final RowMapper<ClassInfo> CLASS_MAPPER =
            (rs, rowNum) -> new ClassInfo(
                    rs.getLong("id"),
                    rs.getLong("major_id"),
                    rs.getString("major_code"),
                    rs.getString("major_name"),
                    rs.getString("code"),
                    rs.getString("name"));

    public OrgRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.majorInsert = new SimpleJdbcInsert(jdbc)
                .withTableName("majors")
                .usingColumns("code", "name")
                .usingGeneratedKeyColumns("id");
        this.classInsert = new SimpleJdbcInsert(jdbc)
                .withTableName("classes")
                .usingColumns("major_id", "code", "name")
                .usingGeneratedKeyColumns("id");
    }

    // ---- majors ----

    public List<Major> findAllMajors() {
        return jdbc.query("SELECT id, code, name FROM majors ORDER BY id", MAJOR_MAPPER);
    }

    public Optional<Major> findMajorById(Long id) {
        return jdbc.query("SELECT id, code, name FROM majors WHERE id = ?", MAJOR_MAPPER, id)
                .stream().findFirst();
    }

    public Long insertMajor(String code, String name) {
        Map<String, Object> params = new HashMap<>();
        params.put("code", code);
        params.put("name", name);
        return majorInsert.executeAndReturnKey(params).longValue();
    }

    public int updateMajor(Long id, String code, String name) {
        return jdbc.update("UPDATE majors SET code = ?, name = ? WHERE id = ?", code, name, id);
    }

    public int deleteMajor(Long id) {
        return jdbc.update("DELETE FROM majors WHERE id = ?", id);
    }

    public int countClassesByMajor(Long majorId) {
        Integer c = jdbc.queryForObject(
                "SELECT COUNT(*) FROM classes WHERE major_id = ?", Integer.class, majorId);
        return c == null ? 0 : c;
    }

    // ---- classes ----

    public List<ClassInfo> findAllClasses() {
        return jdbc.query(
                "SELECT c.id, c.major_id, m.code AS major_code, m.name AS major_name, c.code, c.name " +
                        "FROM classes c JOIN majors m ON m.id = c.major_id ORDER BY c.id",
                CLASS_MAPPER);
    }

    public Optional<ClassInfo> findClassById(Long id) {
        return jdbc.query(
                "SELECT c.id, c.major_id, m.code AS major_code, m.name AS major_name, c.code, c.name " +
                        "FROM classes c JOIN majors m ON m.id = c.major_id WHERE c.id = ?",
                CLASS_MAPPER, id).stream().findFirst();
    }

    public Long insertClass(Long majorId, String code, String name) {
        Map<String, Object> params = new HashMap<>();
        params.put("major_id", majorId);
        params.put("code", code);
        params.put("name", name);
        return classInsert.executeAndReturnKey(params).longValue();
    }

    public int updateClass(Long id, Long majorId, String code, String name) {
        return jdbc.update("UPDATE classes SET major_id = ?, code = ?, name = ? WHERE id = ?",
                majorId, code, name, id);
    }

    public int deleteClass(Long id) {
        return jdbc.update("DELETE FROM classes WHERE id = ?", id);
    }

    public int countStudentProfilesByClass(Long classId) {
        Integer c = jdbc.queryForObject(
                "SELECT COUNT(*) FROM student_profiles WHERE class_id = ?", Integer.class, classId);
        return c == null ? 0 : c;
    }

    public int countAssignmentsByClass(Long classId) {
        Integer c = jdbc.queryForObject(
                "SELECT (SELECT COUNT(*) FROM representative_assignments WHERE class_id = ?) + " +
                        "(SELECT COUNT(*) FROM advisor_assignments WHERE class_id = ?)",
                Integer.class, classId, classId);
        return c == null ? 0 : c;
    }
}
