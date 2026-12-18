package com.example.studentevaluation.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data-access object for administrative user management. A single GROUP_CONCAT
 * subquery returns each user's role codes, avoiding an N+1 query problem.
 */
@Repository
public class UserAdminRepository {

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert userInsert;

    private static final String USER_SELECT =
            "SELECT u.id, u.username, u.full_name, u.enabled, " +
            "(SELECT GROUP_CONCAT(r.code ORDER BY r.code) FROM user_roles ur " +
            " JOIN roles r ON r.id = ur.role_id WHERE ur.user_id = u.id) AS role_codes " +
            "FROM users u ";

    private static final RowMapper<UserAccount> USER_MAPPER = (rs, rowNum) -> {
        String codes = rs.getString("role_codes");
        List<String> roles = (codes == null || codes.isBlank())
                ? List.of() : List.of(codes.split(","));
        return new UserAccount(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getBoolean("enabled"),
                roles);
    };

    private static final RowMapper<Role> ROLE_MAPPER = (rs, rowNum) ->
            new Role(rs.getLong("id"), rs.getString("code"), rs.getString("name"));

    public UserAdminRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.userInsert = new SimpleJdbcInsert(jdbc)
                .withTableName("users")
                .usingColumns("username", "password_hash", "full_name")
                .usingGeneratedKeyColumns("id");
    }

    public List<UserAccount> findAllUsers() {
        return jdbc.query(USER_SELECT + "ORDER BY u.id", USER_MAPPER);
    }

    public Optional<UserAccount> findUserById(Long id) {
        return jdbc.query(USER_SELECT + "WHERE u.id = ?", USER_MAPPER, id).stream().findFirst();
    }

    public Long insertUser(String username, String passwordHash, String fullName) {
        Map<String, Object> params = new HashMap<>();
        params.put("username", username);
        params.put("password_hash", passwordHash);
        params.put("full_name", fullName);
        return userInsert.executeAndReturnKey(params).longValue();
    }

    public void insertUserRoles(Long userId, List<Long> roleIds) {
        for (Long roleId : roleIds) {
            jdbc.update("INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)", userId, roleId);
        }
    }

    public void deleteUserRoles(Long userId) {
        jdbc.update("DELETE FROM user_roles WHERE user_id = ?", userId);
    }

    public int updateUser(Long id, String fullName, boolean enabled) {
        return jdbc.update("UPDATE users SET full_name = ?, enabled = ? WHERE id = ?",
                fullName, enabled, id);
    }

    public int updatePassword(Long id, String passwordHash) {
        return jdbc.update("UPDATE users SET password_hash = ? WHERE id = ?", passwordHash, id);
    }

    public int deleteUser(Long id) {
        return jdbc.update("DELETE FROM users WHERE id = ?", id);
    }

    /** Counts rows in other tables that reference this user (blocks deletion). */
    public int countReferencesToUser(Long userId) {
        Integer c = jdbc.queryForObject(
                "SELECT (SELECT COUNT(*) FROM student_profiles WHERE user_id = ?) + " +
                        "(SELECT COUNT(*) FROM representative_assignments WHERE representative_id = ?) + " +
                        "(SELECT COUNT(*) FROM advisor_assignments WHERE advisor_id = ?) + " +
                        "(SELECT COUNT(*) FROM review_records WHERE reviewer_id = ?) + " +
                        "(SELECT COUNT(*) FROM base_scores WHERE entered_by = ?) + " +
                        "(SELECT COUNT(*) FROM deduction_records WHERE entered_by = ? OR confirmed_by = ?)",
                Integer.class, userId, userId, userId, userId, userId, userId, userId);
        return c == null ? 0 : c;
    }

    public List<Role> findAllRoles() {
        return jdbc.query("SELECT id, code, name FROM roles ORDER BY id", ROLE_MAPPER);
    }
}
