-- ============================================================================
-- Student Comprehensive Evaluation & Conduct Credit Management System
-- Database schema (MySQL 8+ / 9.x)
--
-- This script is IDEMPOTENT: it is safe to run repeatedly. It drops and
-- recreates every table belonging to this application. Run it with:
--
--     mysql -u <user> -p student_evaluation < schema.sql
--
-- It uses:
--   * PRIMARY KEY / FOREIGN KEY / UNIQUE / NOT NULL / CHECK constraints
--   * DECIMAL(10,2) for accurate evaluation-point arithmetic
--   * an optimistic-locking `version` column on the application table
--   * indexes for the ranking and review-queue queries
-- ============================================================================

CREATE DATABASE IF NOT EXISTS student_evaluation
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE student_evaluation;

-- Drop children before parents so foreign keys never block the reset.
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS application_attachments;
DROP TABLE IF EXISTS review_records;
DROP TABLE IF EXISTS application_events;
DROP TABLE IF EXISTS bonus_applications;
DROP TABLE IF EXISTS deduction_records;
DROP TABLE IF EXISTS base_scores;
DROP TABLE IF EXISTS scoring_rules;
DROP TABLE IF EXISTS evaluation_categories;
DROP TABLE IF EXISTS evaluation_periods;
DROP TABLE IF EXISTS representative_assignments;
DROP TABLE IF EXISTS advisor_assignments;
DROP TABLE IF EXISTS student_profiles;
DROP TABLE IF EXISTS user_roles;
DROP TABLE IF EXISTS classes;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS roles;
DROP TABLE IF EXISTS majors;
SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- Identity & organization
-- ----------------------------------------------------------------------------

-- The four system roles. `code` is the stable programmatic identifier used in
-- authorization checks (e.g. ROLE_STUDENT), `name` is the display label.
CREATE TABLE roles (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(50)  NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

-- Every person who can log in. Passwords are stored ONLY as BCrypt hashes.
CREATE TABLE users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
                                  ON UPDATE CURRENT_TIMESTAMP
);

-- Many-to-many link between users and roles (a user may hold several roles,
-- e.g. a class representative is also a student).
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,

    PRIMARY KEY (user_id, role_id),

    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_user_roles_role
        FOREIGN KEY (role_id) REFERENCES roles(id)
);

-- Academic majors (degree programmes).
CREATE TABLE majors (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30)  NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

-- Classes within a major.
CREATE TABLE classes (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    major_id BIGINT      NOT NULL,
    code     VARCHAR(30) NOT NULL UNIQUE,
    name     VARCHAR(100) NOT NULL,

    CONSTRAINT fk_classes_major
        FOREIGN KEY (major_id) REFERENCES majors(id)
);

-- One row per student: links a login account to a class and student number.
CREATE TABLE student_profiles (
    user_id        BIGINT      PRIMARY KEY,
    student_number VARCHAR(30) NOT NULL UNIQUE,
    class_id       BIGINT      NOT NULL,

    CONSTRAINT fk_student_profiles_user
        FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_student_profiles_class
        FOREIGN KEY (class_id) REFERENCES classes(id)
);

-- Assigns a class representative to exactly one class.
CREATE TABLE representative_assignments (
    representative_id BIGINT PRIMARY KEY,
    class_id          BIGINT NOT NULL UNIQUE,

    CONSTRAINT fk_representative_user
        FOREIGN KEY (representative_id) REFERENCES users(id),
    CONSTRAINT fk_representative_class
        FOREIGN KEY (class_id) REFERENCES classes(id)
);

-- Assigns advisors to one or more classes (many-to-many).
CREATE TABLE advisor_assignments (
    advisor_id BIGINT NOT NULL,
    class_id   BIGINT NOT NULL,

    PRIMARY KEY (advisor_id, class_id),

    CONSTRAINT fk_advisor_user
        FOREIGN KEY (advisor_id) REFERENCES users(id),
    CONSTRAINT fk_advisor_class
        FOREIGN KEY (class_id) REFERENCES classes(id)
);

-- ----------------------------------------------------------------------------
-- Evaluation configuration
-- ----------------------------------------------------------------------------

-- An evaluation period separates semesters / academic cycles. (Design
-- enhancement: the instructor's topic does not mandate it, but it keeps
-- historical cycles isolated.)
CREATE TABLE evaluation_periods (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL UNIQUE,
    start_date DATE         NOT NULL,
    end_date   DATE         NOT NULL,
    status     VARCHAR(20)  NOT NULL DEFAULT 'OPEN',

    CONSTRAINT chk_period_dates  CHECK (end_date >= start_date),
    CONSTRAINT chk_period_status CHECK (status IN ('OPEN', 'CLOSED'))
);

-- Configurable evaluation categories (administrator managed).
CREATE TABLE evaluation_categories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(50)  NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    max_score   DECIMAL(10,2) NULL,

    CONSTRAINT chk_category_max_score CHECK (max_score IS NULL OR max_score >= 0)
);

-- Scoring rules grouped under a category, with a default point value.
-- Administrators configure these rather than values being hardcoded in Java.
CREATE TABLE scoring_rules (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id    BIGINT        NOT NULL,
    name           VARCHAR(150)  NOT NULL,
    default_points DECIMAL(10,2) NOT NULL,
    active         BOOLEAN       NOT NULL DEFAULT TRUE,

    CONSTRAINT fk_scoring_rule_category
        FOREIGN KEY (category_id) REFERENCES evaluation_categories(id),
    CONSTRAINT chk_rule_points CHECK (default_points >= 0),
    CONSTRAINT uq_category_rule UNIQUE (category_id, name)
);

-- ----------------------------------------------------------------------------
-- Student applications & reviews
-- ----------------------------------------------------------------------------

-- A student's bonus-point application, following a strict state machine:
--   DRAFT -> PENDING_FIRST_REVIEW -> PENDING_SECOND_REVIEW -> APPROVED
--          \-> RETURNED_TO_STUDENT (editable, resubmittable)
--          \-> REJECTED
-- `version` is used for optimistic locking so two reviewers cannot approve
-- the same application simultaneously. `revision_no` increments each time a
-- returned application is resubmitted.
CREATE TABLE bonus_applications (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id       BIGINT        NOT NULL,
    period_id        BIGINT        NOT NULL,
    rule_id          BIGINT        NOT NULL,
    title            VARCHAR(200)  NOT NULL,
    description      TEXT          NOT NULL,
    requested_points DECIMAL(10,2) NOT NULL,
    approved_points  DECIMAL(10,2),
    status           VARCHAR(30)   NOT NULL DEFAULT 'DRAFT',
    revision_no      INT           NOT NULL DEFAULT 1,
    version          BIGINT        NOT NULL DEFAULT 0,
    submitted_at     DATETIME,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                      ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_application_student
        FOREIGN KEY (student_id) REFERENCES student_profiles(user_id),
    CONSTRAINT fk_application_period
        FOREIGN KEY (period_id) REFERENCES evaluation_periods(id),
    CONSTRAINT fk_application_rule
        FOREIGN KEY (rule_id) REFERENCES scoring_rules(id),

    CONSTRAINT chk_application_requested_points CHECK (requested_points > 0),
    CONSTRAINT chk_application_approved_points CHECK (
        (status = 'APPROVED' AND approved_points IS NOT NULL AND approved_points >= 0)
        OR
        (status <> 'APPROVED' AND approved_points IS NULL)
    ),
    CONSTRAINT chk_application_revision CHECK (revision_no >= 1),
    CONSTRAINT chk_application_status CHECK (status IN (
        'DRAFT',
        'PENDING_FIRST_REVIEW',
        'PENDING_SECOND_REVIEW',
        'RETURNED_TO_STUDENT',
        'APPROVED',
        'REJECTED'
    )),

    INDEX idx_application_student_period (student_id, period_id),
    INDEX idx_application_period_status  (period_id, status)
);

-- Supporting files attached to an application (stored on local disk; this
-- table records the metadata and the on-disk path).
CREATE TABLE application_attachments (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id    BIGINT       NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_path      VARCHAR(500) NOT NULL UNIQUE,
    content_type      VARCHAR(100) NOT NULL,
    file_size         BIGINT       NOT NULL,
    uploaded_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_attachment_application
        FOREIGN KEY (application_id) REFERENCES bonus_applications(id),
    CONSTRAINT chk_attachment_size CHECK (file_size > 0)
);

-- Immutable audit trail of every review decision, across revisions.
-- The unique constraint guarantees at most one decision per
-- (application, revision, tier), preventing duplicate approvals.
CREATE TABLE review_records (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id   BIGINT       NOT NULL,
    reviewer_id      BIGINT       NOT NULL,
    revision_no      INT          NOT NULL,
    review_tier      INT          NOT NULL,       -- 1 = representative, 2 = advisor
    decision         VARCHAR(20)  NOT NULL,
    comments         TEXT,
    confirmed_points DECIMAL(10,2),
    reviewed_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_review_application
        FOREIGN KEY (application_id) REFERENCES bonus_applications(id),
    CONSTRAINT fk_review_reviewer
        FOREIGN KEY (reviewer_id) REFERENCES users(id),

    CONSTRAINT chk_review_tier_decision CHECK (
        (review_tier = 1 AND decision IN ('APPROVE', 'REJECT', 'RETURN'))
        OR
        (review_tier = 2 AND decision IN ('CONFIRM', 'REJECT', 'RETURN'))
    ),
    CONSTRAINT chk_review_confirmed_points CHECK (
        (decision = 'CONFIRM' AND confirmed_points IS NOT NULL AND confirmed_points >= 0)
        OR
        (decision <> 'CONFIRM' AND confirmed_points IS NULL)
    ),
    CONSTRAINT chk_review_revision CHECK (revision_no >= 1),
    CONSTRAINT uq_review_revision_tier UNIQUE (application_id, revision_no, review_tier)
);

-- Immutable log of the student's own submission actions (initial submit and
-- every resubmission after a return). Combined with review_records this yields
-- the complete chronological audit trail required by CR-6B, including the
-- resubmission event's actor and timestamp (not just the review decisions).
CREATE TABLE application_events (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT      NOT NULL,
    actor_id       BIGINT      NOT NULL,
    action         VARCHAR(20) NOT NULL,
    revision_no    INT         NOT NULL,
    occurred_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_event_application
        FOREIGN KEY (application_id) REFERENCES bonus_applications(id),
    CONSTRAINT fk_event_actor
        FOREIGN KEY (actor_id) REFERENCES users(id),
    CONSTRAINT chk_event_action CHECK (action IN ('SUBMITTED', 'RESUBMITTED')),
    CONSTRAINT chk_event_revision CHECK (revision_no >= 1)
);

-- ----------------------------------------------------------------------------
-- Scores & deductions
-- ----------------------------------------------------------------------------

-- A student's base academic score for a period (entered or imported by an
-- advisor/administrator). One row per student per period.
CREATE TABLE base_scores (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT        NOT NULL,
    period_id  BIGINT        NOT NULL,
    score      DECIMAL(10,2) NOT NULL,
    entered_by BIGINT        NOT NULL,
    updated_at TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                 ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_base_score_student
        FOREIGN KEY (student_id) REFERENCES student_profiles(user_id),
    CONSTRAINT fk_base_score_period
        FOREIGN KEY (period_id) REFERENCES evaluation_periods(id),
    CONSTRAINT fk_base_score_entered_by
        FOREIGN KEY (entered_by) REFERENCES users(id),
    CONSTRAINT chk_base_score CHECK (score BETWEEN 0 AND 100),
    CONSTRAINT uq_student_period_base UNIQUE (student_id, period_id)
);

-- Disciplinary deductions. Only CONFIRMED deductions reduce a total score.
CREATE TABLE deduction_records (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id   BIGINT       NOT NULL,
    period_id    BIGINT       NOT NULL,
    category_id  BIGINT       NOT NULL,
    reason       VARCHAR(500) NOT NULL,
    points       DECIMAL(10,2) NOT NULL,
    status       VARCHAR(25)  NOT NULL DEFAULT 'PENDING_CONFIRMATION',
    entered_by   BIGINT       NOT NULL,
    confirmed_by BIGINT,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    confirmed_at DATETIME,

    CONSTRAINT fk_deduction_student
        FOREIGN KEY (student_id) REFERENCES student_profiles(user_id),
    CONSTRAINT fk_deduction_period
        FOREIGN KEY (period_id) REFERENCES evaluation_periods(id),
    CONSTRAINT fk_deduction_category
        FOREIGN KEY (category_id) REFERENCES evaluation_categories(id),
    CONSTRAINT fk_deduction_entered_by
        FOREIGN KEY (entered_by) REFERENCES users(id),
    CONSTRAINT fk_deduction_confirmed_by
        FOREIGN KEY (confirmed_by) REFERENCES users(id),

    CONSTRAINT chk_deduction_points CHECK (points > 0),
    CONSTRAINT chk_deduction_status CHECK (status IN (
        'PENDING_CONFIRMATION',
        'CONFIRMED',
        'REJECTED'
    )),
    CONSTRAINT chk_deduction_confirmation CHECK (
        (status = 'CONFIRMED' AND confirmed_by IS NOT NULL AND confirmed_at IS NOT NULL)
        OR status <> 'CONFIRMED'
    ),

    INDEX idx_deduction_student_period_status (student_id, period_id, status)
);
