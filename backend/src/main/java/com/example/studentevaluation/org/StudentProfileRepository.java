package com.example.studentevaluation.org;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Data-access object for the {@code student_profiles} table. */
@Repository
public class StudentProfileRepository {

    private final JdbcTemplate jdbc;

    private static final String PROFILE_SELECT =
            "SELECT sp.user_id, u.username, u.full_name, sp.student_number, sp.class_id, " +
                    "c.code AS class_code, c.name AS class_name " +
                    "FROM student_profiles sp " +
                    "JOIN users u ON u.id = sp.user_id " +
                    "JOIN classes c ON c.id = sp.class_id ";

    private static final RowMapper<StudentProfileInfo> PROFILE_MAPPER = (rs, rowNum) ->
            new StudentProfileInfo(
                    rs.getLong("user_id"),
                    rs.getString("username"),
                    rs.getString("full_name"),
                    rs.getString("student_number"),
                    rs.getLong("class_id"),
                    rs.getString("class_code"),
                    rs.getString("class_name"));

    public StudentProfileRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<StudentProfileInfo> findAll() {
        return jdbc.query(PROFILE_SELECT + "ORDER BY sp.user_id", PROFILE_MAPPER);
    }

    /** All student profiles in the given classes (for advisor/representative scoping). */
    public List<StudentProfileInfo> findForClasses(List<Long> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(classIds.size(), "?"));
        return jdbc.query(
                PROFILE_SELECT + "WHERE sp.class_id IN (" + placeholders + ") ORDER BY sp.student_number",
                PROFILE_MAPPER, classIds.toArray());
    }

    public Optional<StudentProfileInfo> findByUserId(Long userId) {
        return jdbc.query(PROFILE_SELECT + "WHERE sp.user_id = ?", PROFILE_MAPPER, userId)
                .stream().findFirst();
    }

    public void insert(Long userId, String studentNumber, Long classId) {
        jdbc.update(
                "INSERT INTO student_profiles (user_id, student_number, class_id) VALUES (?, ?, ?)",
                userId, studentNumber, classId);
    }

    public int update(Long userId, String studentNumber, Long classId) {
        return jdbc.update(
                "UPDATE student_profiles SET student_number = ?, class_id = ? WHERE user_id = ?",
                studentNumber, classId, userId);
    }

    public int delete(Long userId) {
        return jdbc.update("DELETE FROM student_profiles WHERE user_id = ?", userId);
    }

    /** Blocks profile deletion when the student already has applications/scores/deductions. */
    public int countReferences(Long userId) {
        Integer c = jdbc.queryForObject(
                "SELECT (SELECT COUNT(*) FROM bonus_applications WHERE student_id = ?) + " +
                        "(SELECT COUNT(*) FROM base_scores WHERE student_id = ?) + " +
                        "(SELECT COUNT(*) FROM deduction_records WHERE student_id = ?)",
                Integer.class, userId, userId, userId);
        return c == null ? 0 : c;
    }

    /** Returns the class (with major info) a student belongs to. */
    public Optional<ClassInfo> findClassByStudent(Long userId) {
        return jdbc.query(
                "SELECT c.id, c.major_id, m.code AS major_code, m.name AS major_name, c.code, c.name " +
                        "FROM classes c JOIN majors m ON m.id = c.major_id " +
                        "JOIN student_profiles sp ON sp.class_id = c.id " +
                        "WHERE sp.user_id = ?",
                (rs, rowNum) -> new ClassInfo(
                        rs.getLong("id"), rs.getLong("major_id"),
                        rs.getString("major_code"), rs.getString("major_name"),
                        rs.getString("code"), rs.getString("name")),
                userId).stream().findFirst();
    }
}
