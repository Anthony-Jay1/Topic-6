# Testing Strategy & Results

Two complementary layers of testing were used, and every result recorded here was
actually executed.

## 1. Automated unit tests (JUnit 5 + Mockito)

Run with `cd backend && mvn test` — **41 tests, 0 failures, 0 errors**.

| Test class | What it verifies |
|------------|------------------|
| `ApplicationServiceTest` (11) | create requires profile + open period + active rule; edit only in editable states; submit transitions DRAFT→PENDING_FIRST_REVIEW and RETURNED→PENDING_FIRST_REVIEW (resubmit); optimistic-lock conflict → 409; delete only drafts; owner-only access |
| `ReviewServiceTest` (11) | first-tier APPROVE→PENDING_SECOND_REVIEW, self-review and wrong-class guards, stale version → conflict, invalid decision; second-tier CONFIRM requires points; batch review applies each item |
| `ScoreServiceTest` (3) | ranking sorts by total descending; competition ranking (ties share a rank); students blocked from full ranking; admins see all |
| `ReportServiceTest` (1) | statistics aggregation: count, average, min/max, bonus/deduction sums, per-class breakdown |
| `CategoryServiceTest` (7) | category create/update/delete guards: missing category → 404, delete blocked while rules exist, rule delete blocked while applications reference it, cap (max_score) validation |
| `DeductionServiceTest` (8) | deduction authorisation (admin vs advisor-of-class vs advisor-of-other-class), confirm/reject state machine, double-decision rejection |

## 2. Integration tests (curl against the running API)

Bash scripts in [`scripts/integration-tests/`](../scripts/integration-tests/) drive
the real HTTP endpoints (session cookie + `X-XSRF-TOKEN` CSRF header) against MySQL.
Totals below are the recorded `PASS` counts per suite.

| Suite | Assertions | Key scenarios covered |
|-------|-----------:|-----------------------|
| Authentication | — | all four roles log in; wrong password → 401; no session → 401; missing CSRF → 403; logout invalidates the session |
| Organization | 10 | major/class CRUD, unique-code conflict |
| Users | 12 | create/update/reset-password/enable-disable/delete; duplicate username → 409 |
| Profiles & assignments | 15 | student profile CRUD, representative & advisor assignment, reference blocking |
| Categories & rules | 11 | category/rule CRUD, active-flag validation |
| Applications | 9 | create→DRAFT, submit, edit-only-when-editable, delete-draft-only |
| Reviews | 24 | first-tier approve/reject/return, self-review prevention, duplicate-decision rejection, advisor batch confirm, review history audit trail |
| Attachments | 17 | valid upload/download, unsupported type → 400, oversized → 400, empty → 400, non-owner upload → 403, owner delete |
| Scores & deductions | 20 | base-score upsert + bounds, deduction confirm/reject, double-decision rejection, student self-service read only |
| Ranking | 12 | total = base + bonus − deduction (103 = 90 + 15 − 2), rank assignment, student blocked from full ranking |
| Statistics & export | 16 | aggregate values match computed totals, `.xlsx` bytes (`PK` magic), correct content-type, student blocked |
| CR-6A category cap | 8 | per-category bonus cap: capped vs raw split, NULL cap = uncapped, cap applied per category |
| CR-6B timeline | 9 | SUBMITTED (rev 1) → RETURN → RESUBMITTED (rev 2); merged submission+review timeline; reviewer access |
| Major ranking | 5 | admin any major, advisor own majors, others 403, capped totals per major |

## 3. Test environment

- JDK 25, Spring Boot 3.5.16, MySQL 9.x on `127.0.0.1:3306`.
- App account `evaluation_app` (least-privilege DML only).
- Demo accounts seeded idempotently by `DemoDataInitializer`.
- Frontend verified with `vite build` (all views compile) and an end-to-end
  login through the Vite proxy.

## 4. Known boundary notes

- Integration suites mutate data and are intended for a development database.
- The attachment module validates content-type + size + extension; deeper
  magic-byte (file signature) inspection is a noted possible enhancement.
