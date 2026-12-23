# Requirements Traceability

Mapping of the project brief to the implementation, so a reviewer can confirm
each requirement is met and where.

| # | Requirement | Where implemented | Verification |
|---|-------------|-------------------|--------------|
| 1 | Four roles: Student, Class Representative, Advisor, Administrator | `roles` table (seeded), `user_roles`, `AppUserDetails.getRoles()` | login as each role returns the correct role list |
| 2 | Role-based access control | `SecurityConfig` (`/api/admin/**` → `ROLE_ADMINISTRATOR`), service-level checks | admin endpoints return 403 for non-admins |
| 3 | Class-level data isolation | `MyOrgController`, `StudentLookupController`, scoped queries in `ReviewService`/`ScoreService`/`BaseScoreService`/`DeductionService` | advisor sees only assigned classes; student sees only self |
| 4 | Module 1 — login & organisation management | `auth`, `security`, `org`, `user` packages | auth + org/user curl suites |
| 5 | Module 2 — configurable categories & scoring rules | `category` package (`CategoryAdminController`, `CategoryController`) | category suite; not hardcoded — seeded then editable |
| 6 | Module 3 — bonus applications + base/deduction entry | `application`, `basescore`, `deduction` packages | application + score suites |
| 7 | Module 4 — first-tier review (class rep) | `ReviewController.firstTierQueue/firstTierReview` | review suite (24 assertions) |
| 8 | Module 5 — second-tier review (advisor, batch) | `ReviewController.secondTierQueue/secondTierReview/batchSecondTierReview` | review suite incl. batch |
| 9 | Module 6 — automated score + ranking | `scoring` package; `Total = Base + Approved Bonus − Confirmed Deductions` | ranking suite: 103 = 90 + 15 − 2 |
| 10 | Module 7 — statistics + Excel export (`.xlsx`) | `report` package (Apache POI `XSSFWorkbook`) | report suite: `PK` magic bytes, correct MIME type |
| 11 | Status workflow with no skipped tiers | `ApplicationService` + `ReviewService` state machine | unit tests + review suite |
| 12 | Prevent self-approval / duplicate final approval / invalid transitions | self-review guard, `uq_review_revision_tier`, status guards, optimistic `version` | review suite (duplicate → 400, conflict → 409) |
| 13 | Only APPROVED bonus / CONFIRMED deductions count | `ScoreRepository` aggregates filter `status = 'APPROVED'` / `'CONFIRMED'` | ranking suite |
| 14 | BCrypt passwords, no plaintext/hash exposure | `SecurityConfig.passwordEncoder`, `UserAccount` omits `password_hash` | reset-password + login suites |
| 15 | Parameterised SQL (no injection) | all `JdbcTemplate` uses `?` placeholders | code review |
| 16 | Backend authorisation (not just UI) | every mutating endpoint re-checks in service | 403 negative tests |
| 17 | Session + CSRF protection | `HttpSessionSecurityContextRepository` + `CookieCsrfTokenRepository` | missing-CSRF → 403 |
| 18 | Safe file upload (type/size/path traversal) | `AttachmentService` (allowlist, 5 MB, UUID names) | attachment suite |
| 19 | No root DB account / least privilege | `database/setup.sh` grants DML only | `evaluation_app` has no DDL |
| 20 | Secrets excluded from Git | `.gitignore` ignores `application-local.properties` | `git status` clean |
| 21 | Meaningful incremental Git commits | feature-by-feature history | `git log` |
| 22 | Honest AI usage log | `docs/AI_USAGE_LOG.md` | documents 4 AI-generated bugs + fixes |
| 23 | Automated testing | `backend/src/test` (41 JUnit tests) + `scripts/integration-tests` | `mvn test` / `mvn package` green |
| 24 | CR-6A — per-category bonus cap | `evaluation_categories.max_score` + `ScoreRepository` `LEAST(SUM(raw), COALESCE(max_score, raw))` | cap suite (8 assertions): NULL cap = uncapped |
| 25 | CR-6B — resubmission audit trail | `application_events` table + `ApplicationService.submit` event insert + `GET /api/applications/{id}/timeline` | timeline suite (9 assertions): SUBMITTED rev 1, RESUBMITTED rev 2 |
| 26 | Ranking by class **and** by major | `ScoreRepository.computeForClasses` / `computeForMajor` + `GET /api/ranking/major` | major-ranking suite (5 assertions): admin any major, advisor own majors |

## Non-functional notes

- **Concurrency**: optimistic locking (`version` column) on applications; status
  guards on deductions; both surface HTTP 409 on conflict.
- **Auditability**: `review_records` is append-only (no update/delete path).
- **Frontend**: role-scoped menu plus a route-level `meta.roles` guard as
  defence in depth — the backend remains the authoritative check.
