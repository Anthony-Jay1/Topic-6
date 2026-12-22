-- ============================================================================
-- Incremental migration — CR-6B: application submission/resubmission events.
-- ============================================================================
-- Non-destructive and purely additive: creates one new table. No existing rows
-- are modified or dropped. Run as the MySQL administrator:
--
--     mysql -h127.0.0.1 -P3306 -u <admin> -p student_evaluation \
--         < database/migrations/20261222_add_application_events.sql
-- ============================================================================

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
