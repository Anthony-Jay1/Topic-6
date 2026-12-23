# Defense Guide & Code Walkthrough

A live-defense cheat sheet. Each section gives the files most likely to be
opened, what to say about them, and the questions to expect.

## 1. Demo script (about 6 minutes)

1. **Login** — sign in as `student` and show the role-specific menu (only
   student items appear). Log out and in as `admin` to show the full admin menu.
2. **Student** — create a bonus application, attach a PDF evidence file, submit it,
   then open **History** to show the submission event on the timeline.
3. **Class rep** (`rep`) — show the first-tier queue, `RETURN` it for rework.
4. **Student** — resubmit; **History** now shows the `RESUBMITTED` event
   (revision 2) beside the earlier return review.
5. **Advisor** (`advisor`) — show the second-tier queue, batch-confirm with points.
6. **Advisor** — enter a base score, add + confirm a deduction.
7. **Advisor** — show the ranking **Class** tab, switch to the **Major** tab, and
   export the Excel file.
8. **Security spot-check** — try `/api/admin/users` as `student` → 403.

## 2. Files most likely to be opened, and what to say

### `security/SecurityConfig.java`
- `passwordEncoder()` — BCrypt; no plaintext or reversible hashing.
- `securityContextRepository()` — explicitly returns `HttpSessionSecurityContextRepository`
  because Spring Security 6 defaults to a *request-scoped* repository, which would
  drop the login between requests.
- `.csrf(...)` — `CookieCsrfTokenRepository.withHttpOnlyFalse()` writes the token
  to a readable cookie; Axios echoes it back as `X-XSRF-TOKEN`. The
  `CsrfTokenRequestAttributeHandler` (non-XOR) is used so the raw token matches.
- `.authorizeHttpRequests(...)` — `/api/auth/login`, `/api/auth/csrf`,
  `/actuator/health`, `/error` are public; `/api/admin/**` needs `ROLE_ADMINISTRATOR`;
  everything else requires authentication.
- `.addFilterAt(jsonLoginFilter, ...)` — replaces the form-login filter with our
  JSON login filter.

### `security/JsonLoginFilter.java`
- Reads `{username, password}` from the request body, builds an
  `UsernamePasswordAuthenticationToken`, delegates to `AuthenticationManager`,
  and hands success/failure to `RestAuthSuccessHandler` / `RestAuthFailureHandler`.
- It sets the `HttpSessionSecurityContextRepository` so the authenticated context
  is persisted to the session (the fix for bug 3.1).

### `application/ApplicationService.java`
- `EDITABLE_STATUSES = {DRAFT, RETURNED_TO_STUDENT}` — the only states a student
  may modify.
- `create` validates the profile exists, the period is `OPEN`, and the rule is
  active, then inserts (starting as `DRAFT`).
- `submit` — `DRAFT → PENDING_FIRST_REVIEW` (first submission) or
  `RETURNED_TO_STUDENT → PENDING_FIRST_REVIEW` with `revision_no + 1` (resubmit).
- `submit` also inserts a `SUBMITTED` / `RESUBMITTED` row into `application_events`
  (actor, revision, timestamp) in the same transaction — the CR-6B audit trail.
- `update` guards with `WHERE version = ?`; 0 rows → `ConflictException` → HTTP 409.

### `review/ReviewService.java`
- `firstTierReview` — resolves the representative's class, rejects self-review,
  checks the student is in that class, checks the status, then `APPROVE →
  PENDING_SECOND_REVIEW`, `REJECT → REJECTED`, `RETURN → RETURNED_TO_STUDENT`.
- `secondTierReview` / `batchSecondTierReview` — `CONFIRM` requires `confirmedPoints >= 0`
  and sets `APPROVED`; the transition is a single `UPDATE ... WHERE version = ?`.
- Every decision is written to the immutable `review_records` table.
- `timeline(applicationId)` merges `application_events` (submissions) with
  `review_records` (reviews) into one chronological `TimelineEvent` list.

### `scoring/ScoreRepository.java` + `ScoreService.java`
- The SQL left-joins `student_profiles` to two aggregate subqueries
  (`status = 'APPROVED'` bonus, `status = 'CONFIRMED'` deduction) so totals are
  computed in one query.
- **CR-6A cap**: the bonus subquery groups approved points per category and applies
  `LEAST(raw, COALESCE(cat.max_score, raw))` — each category is capped by its
  optional `max_score`, and a `NULL` cap means uncapped.
- `ScoreService.rank` sorts by total descending (student number tie-break) and
  assigns competition ranks (equal totals share a rank; the next distinct total
  gets the next position).
- `ScoreService.majorRanking` runs the same capped query scoped by major, with
  least-privilege access (admin any major, advisor only their own majors).

### `attachment/AttachmentService.java`
- `ALLOWED_TYPES` maps content type → extension; anything else → 400.
- `MAX_SIZE_BYTES` = 5 MB; the stored name is `UUID.randomUUID() + ext`, so the
  client can never influence the on-disk path (path-traversal protection).
- `download` re-resolves the stored relative path and verifies it is still inside
  the upload root before streaming.

### `report/ReportService.java`
- `statistics` reuses `scoreService.ranking(...)` so report numbers always match
  the on-screen ranking, then aggregates count/average/min/max/sums/per-class.
- `exportScores` builds an `XSSFWorkbook` (Apache POI), writes header + one row
  per ranked student, auto-sizes columns, and returns the bytes.

### `exception/GlobalExceptionHandler.java`
- One `@RestControllerAdvice` maps every exception to a consistent
  `{status, error, message}` body; the catch-all logs server-side but never
  leaks internal details to the client.

## 3. Anticipated questions

**Why a session instead of JWT?**
The brief asks for session/CSRF *or* a token. Session + CSRF is simpler and
browser-native; the `JSESSIONID` is HttpOnly, and CSRF protects mutating requests.

**How do you prevent a student approving their own application?**
Two layers: the first-tier queue filters out the reviewer's own rows, and
`firstTierReview` throws if `app.studentId().equals(reviewerId)`.

**How is ranking computed when two students tie?**
They get the same rank (competition ranking); the next distinct total gets the
position after the tie. Student number is the deterministic tie-breaker for
display order.

**How do you stop concurrent double-approval?**
The `review_records` table has `uq_review_revision_tier`, and the application
update is guarded by `WHERE version = ?`. A losing request returns 409.

**Why do only APPROVED bonus points count?**
The aggregate subquery filters `status = 'APPROVED'`; pending/returned/rejected
applications never enter the total.

**Why does the app account have no DDL rights?**
Least privilege: the app only needs `SELECT/INSERT/UPDATE/DELETE`. Schema changes
are a separate, intentional migration step run by the administrator.

**How is SQL injection prevented?**
Every query uses `JdbcTemplate` with `?` placeholders — user input is never
concatenated into SQL.

**How are uploaded files protected?**
Content-type allowlist, size cap, server-generated UUID names (no user-controlled
paths), and a re-check that downloads stay inside the upload root.

**How do you know the tests are real?**
`mvn test` runs 41 JUnit tests, and the `scripts/integration-tests` bash suites
print a `PASS`/`FAIL` line per assertion; every result in `docs/TESTING.md` was
executed and recorded.

**How does the per-category bonus cap work (CR-6A)?**
The bonus aggregate subquery sums each student's approved points per category,
then applies `LEAST(raw, COALESCE(cat.max_score, raw))`. A category with
`max_score = NULL` is uncapped; a category with `max_score = 10` contributes at
most 10 points no matter how many raw points were approved. The raw (uncapped)
sum is returned alongside the effective capped sum.

**How is a resubmission distinguished from the first submission (CR-6B)?**
Every `submit()` inserts an `application_events` row with `action` `SUBMITTED`
(revision 1) or `RESUBMITTED` (revision 2+), plus the actor and timestamp. The
timeline endpoint merges these with `review_records`, so a reviewer can see the
full submit → return → resubmit → review history in order.

**Why rank by both class and major?**
The brief requires both. `computeForClasses` ranks within a class; `computeForMajor`
reuses the same capped query scoped by `classes.major_id`, so a student's total is
identical in both views — only the grouping differs.
