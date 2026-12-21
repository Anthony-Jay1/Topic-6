-- ============================================================================
-- Reference / demonstration seed data.
-- Run AFTER schema.sql. Re-runnable (uses explicit ids + ON DUPLICATE guard via
-- INSERT IGNORE so it never duplicates on repeat runs).
--
-- NOTE: demo user accounts are NOT here. They are created on first application
-- boot by DemoDataInitializer, which hashes passwords with BCrypt at runtime.
-- See README.md for the demo account credentials.
-- ============================================================================

USE student_evaluation;

-- Roles ----------------------------------------------------------------------
INSERT IGNORE INTO roles (id, code, name) VALUES
    (1, 'STUDENT',              'Student'),
    (2, 'CLASS_REPRESENTATIVE', 'Class Representative'),
    (3, 'ADVISOR',              'Advisor / Instructor'),
    (4, 'ADMINISTRATOR',        'Administrator');

-- Evaluation categories ------------------------------------------------------
INSERT IGNORE INTO evaluation_categories (id, code, name, description) VALUES
    (1, 'ACADEMIC',          'Academic Performance',
        'Academic achievement and scholarly honours.'),
    (2, 'CIVIC_ETHICS',      'Civic and Ethical Conduct',
        'Recognition of outstanding civic or ethical behaviour.'),
    (3, 'CULTURAL_SPORTS',   'Cultural and Sports Activities',
        'Participation and awards in cultural and sporting events.'),
    (4, 'VOLUNTEER',         'Volunteer Service',
        'Documented volunteer and community service.'),
    (5, 'COMPETITION',       'Competition Awards',
        'Prizes in academic, technical or skills competitions.'),
    (6, 'DISCIPLINARY',      'Disciplinary Deductions',
        'Disciplinary deductions are recorded separately as deduction records.');

-- CR-6A demo cap: Cultural & Sports activities are capped at 10 points (idempotent).
UPDATE evaluation_categories SET max_score = 10.00 WHERE code = 'CULTURAL_SPORTS';

-- Scoring rules (default points per category) ---------------------------------
INSERT IGNORE INTO scoring_rules (id, category_id, name, default_points) VALUES
    (1, 1, 'Academic Excellence Award',             10.00),
    (2, 1, 'Published Academic Paper',              15.00),
    (3, 2, 'Outstanding Civic Conduct',             5.00),
    (4, 3, 'Cultural Activity Participation',       3.00),
    (5, 3, 'Sports Competition Award',              4.00),
    (6, 4, 'Volunteer Service (per 20 hours)',      2.00),
    (7, 5, 'University-level Competition Award',    6.00),
    (8, 5, 'Provincial-level Competition Award',    8.00),
    (9, 5, 'National-level Competition Award',      12.00);

-- Majors ----------------------------------------------------------------------
INSERT IGNORE INTO majors (id, code, name) VALUES
    (1, 'SE', 'Software Engineering'),
    (2, 'CS', 'Computer Science');

-- Classes ----------------------------------------------------------------------
INSERT IGNORE INTO classes (id, major_id, code, name) VALUES
    (1, 1, 'SE2401', 'Software Engineering Class 2401'),
    (2, 1, 'SE2402', 'Software Engineering Class 2402'),
    (3, 2, 'CS2401', 'Computer Science Class 2401'),
    (4, 2, 'CS2402', 'Computer Science Class 2402');

-- Evaluation period ------------------------------------------------------------
INSERT IGNORE INTO evaluation_periods (id, name, start_date, end_date, status) VALUES
    (1, '2026-2027 Academic Year, Semester 1', '2026-09-01', '2027-01-31', 'OPEN');
