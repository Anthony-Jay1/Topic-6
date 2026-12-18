package com.example.studentevaluation.bootstrap;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the four demonstration accounts on first boot, if they do not already
 * exist. Passwords are hashed with BCrypt at runtime, so no pre-computed hash is
 * stored in SQL.
 *
 * <p>This is idempotent: it checks {@code users.username} before inserting, so
 * restarting the application never creates duplicates or overwrites a password
 * the user has changed.
 */
@Component
public class DemoDataInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public DemoDataInitializer(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        createUserIfAbsent("admin", "Admin@123", "System Administrator", "ADMINISTRATOR");
        createUserIfAbsent("advisor", "Advisor@123", "Advisor Chen", "ADVISOR");
        createUserIfAbsent("rep", "Rep@123", "Class Representative Wang",
                "CLASS_REPRESENTATIVE", "STUDENT");
        createUserIfAbsent("student", "Student@123", "Student Li", "STUDENT");
    }

    private void createUserIfAbsent(String username, String rawPassword, String fullName,
                                    String... roleCodes) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, username);
        if (count != null && count > 0) {
            return;
        }

        jdbc.update("INSERT INTO users (username, password_hash, full_name) VALUES (?, ?, ?)",
                username, passwordEncoder.encode(rawPassword), fullName);

        Long userId = jdbc.queryForObject(
                "SELECT id FROM users WHERE username = ?", Long.class, username);

        for (String roleCode : roleCodes) {
            Long roleId = jdbc.queryForObject(
                    "SELECT id FROM roles WHERE code = ?", Long.class, roleCode);
            jdbc.update("INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)", userId, roleId);
        }
    }
}
