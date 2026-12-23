# Final Report — Student Comprehensive Evaluation & Conduct Credit Management System

**Course project (Topic 6, Advanced level) · Taizhou University · Software Engineering**
**Author:** Anthony-Jay1 · **Submission:** 2026-12-24 · **Branch:** `main`

---

## 1. Project overview

A university platform that digitises **student comprehensive evaluation** and
**conduct-credit management**. It replaces paper-based bonus/deduction handling
with a role-based web application covering the whole lifecycle: academic base
scores, student bonus-point applications with supporting evidence, disciplinary
deductions, a two-level approval workflow, automated score calculation, class and
major rankings, statistics and Excel export.

The system implements **four roles** — Student, Class Representative, Advisor,
Administrator — with backend-enforced authorisation and class-level data
isolation, so a user can only ever see and act on data within their scope.

## 2. Technology stack

| Layer | Technology |
|-------|------------|
| Frontend | Vue 3, Vite, Element Plus, Vue Router, Axios, ECharts |
| Backend | Java 25, Spring Boot 3.5.16, Spring Security (session + CSRF), Spring JDBC |
| Database | MySQL 9.x — **17 tables**, `DECIMAL(10,2)` arithmetic, `CHECK`/`UNIQUE` constraints |
| Reports | Apache POI (`.xlsx`) |
| Storage | Local filesystem for supporting attachments |
| Tests | JUnit 5 + Mockito (unit) · bash + `curl` (integration) |

## 3. Requirements coverage

All 26 traceability items in [`docs/REQUIREMENTS.md`](REQUIREMENTS.md) are met,
including the three advanced-level gaps closed after the midterm review:

| # | Requirement | Status |
|---|-------------|--------|
| 1–3 | Roles, RBAC, class-level isolation | ✅ verified by negative HTTP tests |
| 4–10 | Organisation, categories/rules, applications, review, scoring/ranking, statistics/export | ✅ |
| 11–13 | No-skip workflow, approval guards, only APPROVED/CONFIRMED counts | ✅ |
| 14–20 | BCrypt, parameterised SQL, backend authz, session+CSRF, upload safety, least-privilege DB, secrets out of git | ✅ |
| 21–23 | Incremental commits, honest AI log, automated testing | ✅ |
| 24 | **CR-6A** — per-category bonus cap | ✅ `LEAST(raw, COALESCE(max_score, raw))`; NULL = uncapped |
| 25 | **CR-6B** — resubmission audit trail | ✅ `application_events` + merged timeline |
| 26 | Ranking by class **and** by major | ✅ `computeForClasses` / `computeForMajor` |

## 4. Architecture

The backend is organised by **feature packages** (auth, security, org, user,
category, period, application, review, attachment, basescore, deduction, scoring,
report, exception, bootstrap). Each package owns its record types, repository,
service and controller(s). The frontend mirrors this with one API module and one
view per domain, plus a role-scoped layout and a route-level guard.

The 17 tables and their relationships (primary/foreign keys marked in each
table) are shown below, followed by the application's two-tier review state
machine.

![Entity-relationship diagram — 17 tables](diagrams/er-diagram.png)

![Application review state machine](diagrams/state-machine.png)

See [`docs/ARCHITECTURE.md`](ARCHITECTURE.md) for the full data-model notes and
security design, and [`docs/TECHNICAL_WALKTHROUGH.md`](TECHNICAL_WALKTHROUGH.md)
for a line-by-line, source-accurate explanation of every file.

## 5. Implementation highlights

- **Strict state machine** — `DRAFT → PENDING_FIRST_REVIEW → PENDING_SECOND_REVIEW
  → APPROVED/REJECTED`, plus `RETURNED_TO_STUDENT` for rework and resubmission.
  Transitions are guarded by optimistic locking (`version`) and surfaced as HTTP 409.
- **Immutable audit trail** — `review_records` is append-only; the new
  `application_events` table records every submit/resubmit with actor, revision
  and timestamp. Both merge into one chronological timeline.
- **Automated scoring** — one SQL query (`ScoreRepository.SELECT`) computes
  `Total = Base + capped(approved bonus) − confirmed deductions`, with per-category
  caps (CR-6A). The same query powers class ranking, major ranking, statistics and
  the Excel export, so a student's total is identical in every view.
- **Least-privilege data access** — the app connects as `evaluation_app`
  (SELECT/INSERT/UPDATE/DELETE only, no DDL); schema changes are separate,
  non-destructive migrations run by the administrator.

## 6. Midterm changes (CR-6A, CR-6B, major ranking)

| Change | What was added | Migration | Verification |
|--------|----------------|-----------|--------------|
| CR-6A | `evaluation_categories.max_score`; per-category cap in scoring SQL; raw-vs-capped UI | `20261221_add_category_max_score.sql` (ALTER) | `cap_test.sh` 8/8 |
| CR-6B | `application_events` table; event capture on submit; merged timeline endpoint + drawer | `20261222_add_application_events.sql` (CREATE) | `timeline_test.sh` 9/9 |
| Major ranking | `computeForMajor`; `/api/ranking/major`; `/api/majors`; ranking tabs | none (schema-neutral) | `major_ranking_test.sh` 5/5 |

All three are incremental, non-destructive, and reuse the existing capped scoring
query. Full detail in [`docs/TECHNICAL_WALKTHROUGH.md`](TECHNICAL_WALKTHROUGH.md) §15.

## 7. Testing & verification

Every result below was actually executed and recorded.

| Layer | Result |
|-------|--------|
| Unit tests (`mvn test`) | **41 tests, 0 failures, 0 errors** — 6 test classes |
| Integration suites (`scripts/integration-tests`) | **13 suites, ~168 assertions** — all green on the development database |
| Frontend build (`vite build`) | clean, all views compile |
| Regression smoke | class ranking, major ranking, statistics, Excel export, review history, timeline all return expected results |

Integration suites: `org` (10), `user` (12), `profile` (15), `category` (11),
`app` (9), `review` (24), `attachment` (17), `score` (20), `ranking` (12),
`report` (16), `cap` (8), `timeline` (9), `major_ranking` (5).

See [`docs/TESTING.md`](TESTING.md) for the full matrix and
[`scripts/integration-tests/README.md`](../scripts/integration-tests/README.md).

## 8. AI Usage Log (required disclosure)

### (a) AI tools used

- **Claude Code** (Anthropic, model **Claude Opus 5.5**) — architecture guidance,
  code generation, debugging, and technical explanation.
- No other AI coding assistants were used.

### (b) Modules where AI assisted

AI drafted or contributed to every major module, which I then reviewed and
verified individually: database schema (17 tables), Spring Security
authentication (session + CSRF), organization & user management, evaluation
categories & scoring rules, bonus applications, the two-tier review workflow,
evidence attachments, base scores & deductions, scoring & ranking, statistics &
Excel export, the Vue 3 frontend (all roles), the Mockito unit tests, and the
midterm changes CR-6A (point cap), CR-6B (audit trail) and major ranking.

### (c) AI-generated bugs caught and fixed (4)

1. **Login returned 200 but every later request returned 401** — Spring Security 6
   defaults to a request-scoped security context, so the JSON login filter never
   persisted the session. Fixed with an explicit `HttpSessionSecurityContextRepository`.
2. **Creating a user returned 409** — `SimpleJdbcInsert` generated an INSERT over
   all columns, binding NULL to NOT-NULL columns. Fixed with `.usingColumns(...)`.
3. **Unit tests failed on the first `mvn test`** — a duplicated Mockito stub
   silently overrode the first, and a ranking test stubbed an immutable
   `List.of(...)` while the service sorts in place. Fixed with consecutive
   stubbing and `new ArrayList<>(...)`.
4. **Major-ranking integration test returned HTTP 000** — the test's status helper
   was called with a stray `GET` argument, building an invalid URL. Fixed by
   removing the argument.

### (d) How AI output was verified

Every module was compiled (`mvn compile`) or built (`vite build`) before commit;
backend behaviour was checked with real `curl` requests against the running app
and MySQL; automated tests (`mvn test`, 41 tests) and the bash/curl integration
suites pin the key business rules. No result is recorded as "passed" unless it
was actually executed, and the commit history is incremental (one feature or fix
at a time) — no bulk dump, no fabricated history. Full detail in
[`docs/AI_USAGE_LOG.md`](AI_USAGE_LOG.md).

## 9. Version control

- **45+ commits** on `main`, one feature or fix per commit, pushed same-day.
- Tags: `pre-midterm-baseline` (midterm snapshot) and `v1.0.0` (final submission).

## 10. Known limitations & future work

- Attachments validate content-type, size and extension; deeper magic-byte
  (file-signature) inspection is a noted possible enhancement.
- The integration suites mutate a development database; a clean re-seed
  (`database/setup.sh`) is required before a fresh full-suite run.

## 11. Conclusion

The project meets the advanced-level brief in full: all required modules, the
two-level review workflow, immutable audit trails, per-category caps, class and
major ranking, statistics and `.xlsx` export are implemented and verified. The
system is defence-ready with a source-accurate technical walkthrough, a live
demo script, and a Q&A guide in [`docs/DEFENSE_GUIDE.md`](DEFENSE_GUIDE.md).
