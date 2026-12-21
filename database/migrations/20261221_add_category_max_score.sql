-- ============================================================================
-- Incremental migration — CR-6A: per-category bonus point cap.
-- ============================================================================
-- Non-destructive and purely structural: adds a nullable column and a CHECK
-- constraint. No existing rows are modified, deleted or dropped. Safe to run
-- against the live database, preserving all existing data.
--
-- Run as the MySQL administrator (the least-privilege app user has no DDL):
--
--     mysql -h127.0.0.1 -P3306 -u <admin> -p student_evaluation \
--         < database/migrations/20261221_add_category_max_score.sql
-- ============================================================================

ALTER TABLE evaluation_categories
    ADD COLUMN max_score DECIMAL(10,2) NULL,
    ADD CONSTRAINT chk_category_max_score CHECK (max_score IS NULL OR max_score >= 0);
