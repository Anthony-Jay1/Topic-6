package com.example.studentevaluation.auth;

import com.example.studentevaluation.security.AppUserDetails;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data-access object for the {@code users} / {@code roles} / {@code user_roles}
 * tables. Uses plain JDBC (parameterised queries) so no password hash is ever
 * concatenated into a query string.
 */
@Repository
public class UserRepository {

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Loads a user and their role codes. The {@code ?} placeholders are bound
     * as parameters, protecting against SQL injection.
     */
    public Optional<AppUserDetails> findByUsername(String username) {
        List<AppUserDetails> users = jdbc.query(
                "SELECT id, username, password_hash, full_name, enabled " +
                        "FROM users WHERE username = ?",
                (rs, rowNum) -> {
                    Long id = rs.getLong("id");
                    List<String> roles = findRolesByUserId(id);
                    return new AppUserDetails(
                            id,
                            rs.getString("username"),
                            rs.getString("password_hash"),
                            rs.getString("full_name"),
                            rs.getBoolean("enabled"),
                            roles);
                },
                username);
        return users.stream().findFirst();
    }

    private List<String> findRolesByUserId(Long userId) {
        return jdbc.queryForList(
                "SELECT r.code FROM roles r " +
                        "JOIN user_roles ur ON ur.role_id = r.id " +
                        "WHERE ur.user_id = ?",
                String.class,
                userId);
    }
}
