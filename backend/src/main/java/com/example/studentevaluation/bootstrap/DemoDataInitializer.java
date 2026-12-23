package com.example.studentevaluation.bootstrap;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the demonstration accounts and a populated demo dataset on first boot,
 * if they do not already exist. Passwords are hashed with BCrypt at runtime, so
 * no pre-computed hash is stored in SQL.
 *
 * <p>This is idempotent: every step checks for the record it would create (by
 * username or natural key) before inserting, so restarting the application never
 * duplicates data or overwrites anything the user has changed.</p>
 *
 * <p>What it seeds, so a fresh setup is a working demo out of the box:</p>
 * <ul>
 *   <li>the four role accounts (admin, advisor, rep, student);</li>
 *   <li>five extra students so the class has a realistic roster;</li>
 *   <li>a student profile for each demo student (class SE2401);</li>
 *   <li>the class's representative and advisor assignments;</li>
 *   <li>a base score for each student so ranking and statistics are populated.</li>
 * </ul>
 */
@Component
public class DemoDataInitializer implements CommandLineRunner {

    private static final long DEMO_CLASS_ID = 1L;
    private static final long DEMO_PERIOD_ID = 1L;

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public DemoDataInitializer(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // The four role accounts.
        createUserIfAbsent("admin", "Admin@123", "System Administrator", "ADMINISTRATOR");
        createUserIfAbsent("advisor", "Advisor@123", "Advisor Chen", "ADVISOR");
        createUserIfAbsent("rep", "Rep@123", "Class Representative Wang",
                "CLASS_REPRESENTATIVE", "STUDENT");
        createUserIfAbsent("student", "Student@123", "Student Li", "STUDENT");

        // Extra demo students, so the class has a realistic roster.
        createUserIfAbsent("stu2", "Student@123", "Zhang Wei", "STUDENT");
        createUserIfAbsent("stu3", "Student@123", "Chen Jie", "STUDENT");
        createUserIfAbsent("stu4", "Student@123", "Liu Yang", "STUDENT");
        createUserIfAbsent("stu5", "Student@123", "Huang Min", "STUDENT");
        createUserIfAbsent("stu6", "Student@123", "Zhao Lei", "STUDENT");

        // Student profiles (one per demo student, in class SE2401).
        createProfileIfAbsent("student", "S2002");
        createProfileIfAbsent("rep", "S2001");
        createProfileIfAbsent("stu2", "S2003");
        createProfileIfAbsent("stu3", "S2004");
        createProfileIfAbsent("stu4", "S2005");
        createProfileIfAbsent("stu5", "S2006");
        createProfileIfAbsent("stu6", "S2007");

        // The class's reviewer assignments.
        assignRepresentativeIfAbsent("rep");
        assignAdvisorIfAbsent("advisor");

        // Base scores so ranking and statistics show a populated class.
        Long advisorId = userId("advisor");
        createBaseScoreIfAbsent("student", 90.00, advisorId);
        createBaseScoreIfAbsent("stu2", 85.00, advisorId);
        createBaseScoreIfAbsent("stu3", 92.00, advisorId);
        createBaseScoreIfAbsent("stu4", 78.00, advisorId);
        createBaseScoreIfAbsent("stu5", 88.00, advisorId);
        createBaseScoreIfAbsent("stu6", 95.00, advisorId);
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

    private Long userId(String username) {
        return jdbc.queryForObject(
                "SELECT id FROM users WHERE username = ?", Long.class, username);
    }

    private void createProfileIfAbsent(String username, String studentNumber) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM student_profiles WHERE student_number = ?",
                Integer.class, studentNumber);
        if (count != null && count > 0) {
            return;
        }
        jdbc.update("INSERT INTO student_profiles (user_id, student_number, class_id) VALUES (?, ?, ?)",
                userId(username), studentNumber, DEMO_CLASS_ID);
    }

    private void assignRepresentativeIfAbsent(String username) {
        Long uid = userId(username);
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM representative_assignments WHERE representative_id = ?",
                Integer.class, uid);
        if (count != null && count > 0) {
            return;
        }
        jdbc.update("INSERT INTO representative_assignments (representative_id, class_id) VALUES (?, ?)",
                uid, DEMO_CLASS_ID);
    }

    private void assignAdvisorIfAbsent(String username) {
        Long uid = userId(username);
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM advisor_assignments WHERE advisor_id = ? AND class_id = ?",
                Integer.class, uid, DEMO_CLASS_ID);
        if (count != null && count > 0) {
            return;
        }
        jdbc.update("INSERT INTO advisor_assignments (advisor_id, class_id) VALUES (?, ?)",
                uid, DEMO_CLASS_ID);
    }

    private void createBaseScoreIfAbsent(String username, double score, Long enteredBy) {
        Long uid = userId(username);
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM base_scores WHERE student_id = ? AND period_id = ?",
                Integer.class, uid, DEMO_PERIOD_ID);
        if (count != null && count > 0) {
            return;
        }
        jdbc.update("INSERT INTO base_scores (student_id, period_id, score, entered_by) VALUES (?, ?, ?, ?)",
                uid, DEMO_PERIOD_ID, score, enteredBy);
    }
}
