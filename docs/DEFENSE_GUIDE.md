# Defense Guide & Code Walkthrough

A live-defense cheat sheet. Each section gives the files most likely to be
opened, what to say about them, and the questions to expect.

## 1. Demo script (about 6 minutes)

1. **Login** — sign in as `student` and show the role-specific menu (only
   student items appear). Log out and in as `admin` to show the full admin menu.
2. **Student** — create a bonus application, attach a PDF evidence file, submit it.
3. **Class rep** (`rep`) — show the first-tier queue, `APPROVE` it.
4. **Advisor** (`advisor`) — show the second-tier queue, batch-confirm with points.
5. **Advisor** — enter a base score, add + confirm a deduction.
6. **Advisor** — show the ranking (total = base + bonus − deduction) and export
   the Excel file.
7. **Security spot-check** — try `/api/admin/users` as `student` → 403.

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
- `update` guards with `WHERE version = ?`; 0 rows → `ConflictException` → HTTP 409.

### `review/ReviewService.java`
- `firstTierReview` — resolves the representative's class, rejects self-review,
  checks the student is in that class, checks the status, then `APPROVE →
  PENDING_SECOND_REVIEW`, `REJECT → REJECTED`, `RETURN → RETURNED_TO_STUDENT`.
- `secondTierReview` / `batchSecondTierReview` — `CONFIRM` requires `confirmedPoints >= 0`
  and sets `APPROVED`; the transition is a single `UPDATE ... WHERE version = ?`.
- Every decision is written to the immutable `review_records` table.

### `scoring/ScoreRepository.java` + `ScoreService.java`
- The SQL left-joins `student_profiles` to two aggregate subqueries
  (`status = 'APPROVED'` bonus, `status = 'CONFIRMED'` deduction) so totals are
  computed in one query.
- `ScoreService.rank` sorts by total descending (student number tie-break) and
  assigns competition ranks (equal totals share a rank; the next distinct total
  gets the next position).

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
`mvn test` runs 26 JUnit tests, and the `scripts/integration-tests` bash suites
print a `PASS`/`FAIL` line per assertion; every result in `docs/TESTING.md` was
executed and recorded.
