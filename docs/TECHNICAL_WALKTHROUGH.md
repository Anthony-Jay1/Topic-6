# Technical Walkthrough — Student Comprehensive Evaluation & Conduct Credit Management System

This document is a complete, source-accurate walkthrough of the working
implementation. Every class name, method, table, column and constraint below
exists verbatim in the code. It is written in two layers for each topic:

- **Plain English** — what the part does and why it matters.
- **Technical detail** — exact classes, methods, SQL and file paths.

> How to read this: first pass, read only the "Plain English" paragraphs to get
> the mental model. Second pass, read the "Technical detail" to be able to
> explain any file the instructor opens.

---

## 0. The system in one paragraph

Students apply for bonus points (e.g. "Academic Excellence Award, 10 points") in
an open evaluation period. A **class representative** reviews first; if approved,
an **advisor** reviews second and confirms the final points. An advisor also
enters each student's **base academic score** and any **disciplinary deductions**.
The system then computes `Total = Base + Approved Bonus − Confirmed Deductions`,
ranks each class, and exports the result to Excel. Every action is guarded by
role checks, class-level data isolation, and (for applications) optimistic
locking so two reviewers cannot approve the same application at once.

---

## 1. Project directory structure

**Plain English:** The repository has four top-level areas — the database
scripts, the Java backend, the Vue frontend, and documentation — plus a
`scripts/` folder of integration-test shells.

**Technical detail** (paths relative to repo root `student-evaluation-system-v2/`):

```
├── database/                     # SQL + one-time setup
│   ├── schema.sql                # idempotent DDL: 17 tables, constraints, indexes
│   ├── seed.sql                  # reference data: roles, categories, rules, majors, classes, period
│   └── setup.sh                  # creates DB + least-privilege user + runs schema/seed
├── backend/                      # Spring Boot 3.5.16 (Java 25)
│   ├── pom.xml                   # deps: web, jdbc, security, validation, actuator, POI, mysql, test
│   ├── config/                   # git-ignored local secrets (application-local.properties)
│   └── src/main/java/com/example/studentevaluation/
│       ├── StudentEvaluationApplication.java   # @SpringBootApplication entry point
│       ├── auth/                 # /api/auth/csrf, /api/auth/me, UserRepository, LoginRequest, CurrentUserResponse
│       ├── security/             # SecurityConfig, JsonLoginFilter, handlers, AppUserDetails, DatabaseUserDetailsService, SecurityUtils
│       ├── config/               # SecurityConfig (the Spring Security filter chain)
│       ├── bootstrap/            # DemoDataInitializer (idempotent demo accounts)
│       ├── exception/            # ApiError + GlobalExceptionHandler + 3 app exceptions
│       ├── org/                  # majors, classes, student profiles, rep/advisor assignments, my-org, student lookup
│       ├── user/                 # user accounts + roles (admin)
│       ├── category/             # evaluation categories + scoring rules
│       ├── period/               # evaluation periods
│       ├── application/          # bonus applications + lifecycle
│       ├── review/               # two-tier review + audit trail
│       ├── attachment/           # evidence file upload/download
│       ├── basescore/            # base score entry
│       ├── deduction/            # deduction entry + confirmation
│       ├── scoring/              # totals + ranking
│       └── report/               # statistics + Excel export
│   └── src/test/java/...         # 41 JUnit tests (application, review, scoring, report, category, deduction)
├── frontend/                     # Vue 3 + Vite + Element Plus SPA
│   ├── vite.config.js            # dev server + /api proxy to 127.0.0.1:8080
│   ├── index.html                # SPA shell
│   └── src/
│       ├── main.js               # app bootstrap + Element Plus + router
│       ├── App.vue               # <router-view />
│       ├── router/index.js       # all routes + auth/role guard
│       ├── stores/auth.js        # reactive in-memory auth state
│       ├── api/                  # one module per backend domain (axios)
│       ├── layouts/MainLayout.vue# role-scoped sidebar + header
│       ├── utils/error.js        # error message extraction + status labels
│       └── views/                # LoginView, DashboardView, NotFoundView + per-module views
├── scripts/integration-tests/    # bash+curl suites (13 suites, ~168 assertions)
└── docs/                         # ARCHITECTURE, REQUIREMENTS, TESTING, AI_USAGE_LOG, DEFENSE_GUIDE, this file
```

---

## 2. Database schema — every table, column, key and constraint

**Plain English:** 17 tables in `student_evaluation`. Three groups: identity &
organization, evaluation configuration, and applications/scores. Every foreign
key ties a row back to its parent; every money-like value is `DECIMAL(10,2)` to
avoid floating-point rounding in points arithmetic; `CHECK` constraints push
business rules down into the database as a second line of defence.

**Technical detail** — the DDL is in `database/schema.sql`. It is idempotent
(`CREATE DATABASE IF NOT EXISTS`, `DROP TABLE IF EXISTS`, `SET FOREIGN_KEY_CHECKS`).

### Group A — identity & organization

| Table | Columns (type) | Key/constraint notes |
|-------|----------------|----------------------|
| `roles` | `id BIGINT`, `code VARCHAR(50)`, `name VARCHAR(100)` | PK `id`; `code` UNIQUE |
| `users` | `id BIGINT`, `username VARCHAR(50)`, `password_hash VARCHAR(255)`, `full_name VARCHAR(100)`, `enabled BOOLEAN DEFAULT TRUE`, `created_at`, `updated_at TIMESTAMP ... ON UPDATE CURRENT_TIMESTAMP` | PK `id`; `username` UNIQUE; only BCrypt hashes stored |
| `user_roles` | `user_id`, `role_id` | PK `(user_id, role_id)`; FK→`users(id)`, FK→`roles(id)` |
| `majors` | `id`, `code VARCHAR(30)`, `name VARCHAR(100)` | PK `id`; `code` UNIQUE |
| `classes` | `id`, `major_id`, `code VARCHAR(30)`, `name VARCHAR(100)` | PK `id`; `code` UNIQUE; FK `major_id`→`majors(id)` |
| `student_profiles` | `user_id`, `student_number VARCHAR(30)`, `class_id` | PK `user_id` (1:1 with users); `student_number` UNIQUE; FK→`users(id)`, FK→`classes(id)` |
| `representative_assignments` | `representative_id`, `class_id` | PK `representative_id`; `class_id` UNIQUE (one rep per class); FK→`users`, FK→`classes` |
| `advisor_assignments` | `advisor_id`, `class_id` | PK `(advisor_id, class_id)` (many-to-many); FK→`users`, FK→`classes` |

### Group B — evaluation configuration

| Table | Columns | Key/constraint notes |
|-------|---------|----------------------|
| `evaluation_periods` | `id`, `name`, `start_date DATE`, `end_date DATE`, `status VARCHAR(20) DEFAULT 'OPEN'` | PK `id`; `name` UNIQUE; `CHECK end_date >= start_date`; `CHECK status IN ('OPEN','CLOSED')` |
| `evaluation_categories` | `id`, `code`, `name`, `description VARCHAR(500)`, `active BOOLEAN DEFAULT TRUE`, `max_score DECIMAL(10,2) NULL` | PK `id`; `code` UNIQUE; `CHECK max_score >= 0` — CR-6A per-category bonus cap (`NULL` = uncapped) |
| `scoring_rules` | `id`, `category_id`, `name VARCHAR(150)`, `default_points DECIMAL(10,2)`, `active BOOLEAN DEFAULT TRUE` | PK `id`; FK→`evaluation_categories(id)`; `CHECK default_points >= 0`; UNIQUE `(category_id, name)` |

### Group C — applications, reviews, scores

| Table | Columns | Key/constraint notes |
|-------|---------|----------------------|
| `bonus_applications` | `id`, `student_id`, `period_id`, `rule_id`, `title VARCHAR(200)`, `description TEXT`, `requested_points DECIMAL(10,2)`, `approved_points DECIMAL(10,2) NULL`, `status VARCHAR(30) DEFAULT 'DRAFT'`, `revision_no INT DEFAULT 1`, `version BIGINT DEFAULT 0`, `submitted_at DATETIME NULL`, `created_at`, `updated_at ... ON UPDATE` | PK `id`; FK→`student_profiles(user_id)`, FK→`evaluation_periods(id)`, FK→`scoring_rules(id)`; `CHECK requested_points > 0`; `CHECK` (approved_points present ≥ 0 only when status='APPROVED'); `CHECK revision_no >= 1`; `CHECK status IN (6 values)`; indexes `(student_id, period_id)` and `(period_id, status)` |
| `application_attachments` | `id`, `application_id`, `original_filename VARCHAR(255)`, `storage_path VARCHAR(500)`, `content_type VARCHAR(100)`, `file_size BIGINT`, `uploaded_at` | PK `id`; `storage_path` UNIQUE; FK→`bonus_applications(id)`; `CHECK file_size > 0` |
| `review_records` | `id`, `application_id`, `reviewer_id`, `revision_no INT`, `review_tier INT` (1=rep, 2=advisor), `decision VARCHAR(20)`, `comments TEXT`, `confirmed_points DECIMAL(10,2) NULL`, `reviewed_at` | PK `id`; FK→`bonus_applications(id)`, FK→`users(id)`; `CHECK` tier-1 only APPROVE/REJECT/RETURN, tier-2 only CONFIRM/REJECT/RETURN; `CHECK` CONFIRM ⇒ confirmed_points NOT NULL ≥ 0; **UNIQUE `(application_id, revision_no, review_tier)`** — prevents double approval |
| `application_events` | `id`, `application_id`, `actor_id`, `action VARCHAR(20)`, `revision_no INT`, `occurred_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP` | PK `id`; FK→`bonus_applications(id)`, FK→`users(id)`; `CHECK action IN ('SUBMITTED','RESUBMITTED')`; `CHECK revision_no >= 1` — CR-6B append-only submission audit |
| `base_scores` | `id`, `student_id`, `period_id`, `score DECIMAL(10,2)`, `entered_by`, `updated_at` | PK `id`; FK→`student_profiles(user_id)`, FK→`evaluation_periods(id)`, FK→`users(id)`; `CHECK score BETWEEN 0 AND 100`; **UNIQUE `(student_id, period_id)`** |
| `deduction_records` | `id`, `student_id`, `period_id`, `category_id`, `reason VARCHAR(500)`, `points DECIMAL(10,2)`, `status VARCHAR(25) DEFAULT 'PENDING_CONFIRMATION'`, `entered_by`, `confirmed_by NULL`, `created_at`, `confirmed_at DATETIME NULL` | PK `id`; FK→`student_profiles(user_id)`, FK→`evaluation_periods(id)`, FK→`evaluation_categories(id)`, FK→`users(id)` (entered_by), FK→`users(id)` (confirmed_by); `CHECK points > 0`; `CHECK status IN (PENDING_CONFIRMATION, CONFIRMED, REJECTED)`; `CHECK` CONFIRMED ⇒ confirmed_by AND confirmed_at present; index `(student_id, period_id, status)` |

**Why `DECIMAL(10,2)` and not `DOUBLE`:** points must add up exactly (e.g.
`103.00 = 90.00 + 15.00 − 2.00`); binary floating point would risk `102.999…`.

**Why `version BIGINT` on `bonus_applications`:** optimistic concurrency control —
see section 8.

---

## 3. Every Java class and its responsibility

**Plain English:** The backend is split into feature packages. Each package has
records (immutable data shapes), a repository (SQL), a service (business rules),
and a controller (HTTP). The `security`/`auth` packages handle login; `exception`
normalises errors.

**Technical detail** — full class list:

- **`StudentEvaluationApplication`** — `@SpringBootApplication` main entry.
- **`config/SecurityConfig`** — the Spring Security filter chain, BCrypt bean,
  `AuthenticationManager`, `HttpSessionSecurityContextRepository`, JSON login filter.
- **`security/JsonLoginFilter`** — reads JSON login body, delegates to `AuthenticationManager`.
- **`security/RestAuthSuccessHandler` / `RestAuthFailureHandler`** — 200/401 JSON responses.
- **`security/DatabaseUserDetailsService`** — loads a user by username for `DaoAuthenticationProvider`.
- **`security/AppUserDetails`** — implements `UserDetails`; holds `id`, `fullName`, `roles`; authorities are `ROLE_<CODE>`.
- **`security/SecurityUtils`** — `currentUser()` from the `SecurityContextHolder`.
- **`auth/AuthController`** — `GET /api/auth/csrf`, `GET /api/auth/me`.
- **`auth/UserRepository`** — loads user + role codes for login.
- **`auth/LoginRequest`**, **`auth/CurrentUserResponse`** — request/response records.
- **`bootstrap/DemoDataInitializer`** — `CommandLineRunner` that creates the 4 demo accounts idempotently.
- **`exception/ApiError`**, **`GlobalExceptionHandler`**, plus `NotFoundException`, `BadRequestException`, `ConflictException`.
- **`org/`** — `Major`, `ClassInfo`, `StudentProfileInfo`, `RepresentativeAssignment`, `AdvisorAssignment` (records); `OrgRepository`, `StudentProfileRepository`, `AssignmentRepository` (SQL); `OrgService`, `StudentProfileService`, `AssignmentService` (rules); `OrgAdminController`, `StudentProfileAdminController`, `AssignmentAdminController`, `MyOrgController`, `StudentLookupController` (HTTP); DTOs under `org/dto/`.
- **`user/`** — `UserAccount`, `Role` (records); `UserAdminRepository`, `UserAdminService`; `UserAdminController`, `RoleController`; DTOs `CreateUserRequest`, `UpdateUserRequest`, `ResetPasswordRequest`.
- **`category/`** — `EvaluationCategory`, `ScoringRule` (records); `CategoryRepository`, `CategoryService`; `CategoryAdminController`, `CategoryController`; DTOs `CategoryRequest`, `RuleRequest`.
- **`period/`** — `EvaluationPeriod` (record); `PeriodRepository`, `PeriodController`.
- **`application/`** — `BonusApplication` (record, 20 fields); `ApplicationRepository`, `ApplicationService`; `ApplicationController`; DTOs `CreateApplicationRequest`, `UpdateApplicationRequest`.
- **`review/`** — `ReviewRecord` (record); `ReviewRepository`, `ReviewService`; `ReviewController`; DTOs `ReviewRequest`, `BatchReviewItem`, `BatchReviewRequest`.
- **`attachment/`** — `Attachment`, `AttachmentDownload` (records); `AttachmentRepository`, `AttachmentService`; `AttachmentController`.
- **`basescore/`** — `BaseScore` (record); `BaseScoreRepository`, `BaseScoreService`; `BaseScoreController`; DTO `BaseScoreRequest`.
- **`deduction/`** — `DeductionRecord` (record); `DeductionRepository`, `DeductionService`; `DeductionController`; DTOs `DeductionRequest`, `DeductionDecisionRequest`.
- **`scoring/`** — `StudentScore` (record); `ScoreRepository`, `ScoreService`; `ScoreController`.
- **`report/`** — `StatisticsOverview`, `ClassStat` (records); `ReportService`; `ReportController`.

The layering rule: **controller** = HTTP + validation; **service** = business
rules + authorisation + `@Transactional`; **repository** = parameterised SQL via
`JdbcTemplate`/`SimpleJdbcInsert`.

---

## 4. Important methods — parameters, return type, logic

**Plain English:** the interesting logic lives in the services. The key idea
everywhere is: *validate, then change state through a guarded SQL update, then
re-read and return the fresh row.*

**Technical detail** — the methods most likely to be examined:

### `application/ApplicationService`
- `BonusApplication create(Long studentId, CreateApplicationRequest req)` — checks a profile exists (`requireProfile`), the period is `OPEN` (`requireOpenPeriod`), the rule is active (`requireActiveRule`); inserts; returns the row.
- `BonusApplication update(Long id, Long studentId, UpdateApplicationRequest req)` — loads via `getMine` (owner check), rejects non-editable status, re-checks rule active, calls `repo.updateContent(..., app.version())`; 0 rows → `ConflictException`.
- `BonusApplication submit(Long id, Long studentId)` — `DRAFT` → `repo.submit`; `RETURNED_TO_STUDENT` → `repo.resubmit` (bumps `revision_no`); any other status → `BadRequestException`.
- `void delete(Long id, Long studentId)` — only `DRAFT` may be deleted.

### `review/ReviewService`
- `List<BonusApplication> firstTierQueue(Long reviewerId)` — resolves the rep's class, returns `findPendingFirstTierByClass`, **filtered to exclude the reviewer's own rows**.
- `ReviewRecord firstTierReview(Long reviewerId, Long applicationId, ReviewRequest req)` — self-review guard, class-scope guard, status guard, `switch(decision)` → new status, `appRepo.transition(..., app.version())` (0 → 409), writes the audit row.
- `List<BonusApplication> secondTierQueue(Long reviewerId)` — the advisor's classes, pending second tier.
- `ReviewRecord secondTierReview(...)` / `List<ReviewRecord> batchSecondTierReview(...)` — both delegate to `applySecondTierDecision`: `CONFIRM` requires `confirmedPoints >= 0`, sets `APPROVED`; `REJECT` → `REJECTED`; `RETURN` → `RETURNED_TO_STUDENT`; guarded transition + audit insert.
- `List<ReviewRecord> reviewHistory(Long applicationId)` — owner, admin, or class reviewer may view.

### `scoring/ScoreService`
- `List<StudentScore> ranking(AppUserDetails operator, Long periodId)` — admin → `computeAll`; advisor → `computeForClasses`; students → `AccessDeniedException`; then sorts and ranks.
- `StudentScore mine(Long studentId, Long periodId)` — the caller's own total.
- `List<StudentScore> rank(List<StudentScore> rows)` — sort by `total` desc then `studentNumber`; standard competition ranking.

### `attachment/AttachmentService`
- `Attachment upload(Long userId, Long applicationId, MultipartFile file)` — owner-only, not-finalised check, empty/size/type checks, UUID storage name, `Files.copy`, insert metadata.
- `AttachmentDownload download(...)` / `void delete(...)` — path-containment re-check before read/delete.

### `report/ReportService`
- `StatisticsOverview statistics(AppUserDetails, Long periodId)` — aggregates `count/avg/max/min/bonusSum/deductionSum/byClass` from the ranked rows.
- `byte[] exportScores(AppUserDetails, Long periodId)` — builds an `XSSFWorkbook`, one row per ranked student, `autoSizeColumn`, returns bytes.

### `user/UserAdminService`
- `UserAccount createUser(CreateUserRequest)` — BCrypt-hash then insert; roles resolved from codes.
- `void deleteUser(Long id)` — `preventSelfDeletion`, `countReferencesToUser` guard, then delete roles + user.

---

## 5. Frontend — pages, components, routing, state, API calls

**Plain English:** a Vue 3 single-page app. One `MainLayout` with a sidebar whose
menu items appear or disappear based on the logged-in user's roles. Each page
calls one of the typed `api/*.js` modules; all requests go through one Axios
instance that attaches the session cookie and CSRF header automatically.

**Technical detail:**

- **Routing** (`src/router/index.js`): all protected pages are children of `/`
  (`MainLayout`); `/login` and the 404 page are `meta.public`. A `beforeEach`
  guard restores the session once (`fetchMe()`), redirects to `/login` on 401,
  and enforces optional `meta.roles` (defence in depth — the backend is the
  authority).
- **State** (`src/stores/auth.js`): a tiny `reactive({ user, initialized })`.
- **HTTP** (`src/api/http.js`): one `axios.create({ baseURL:'/api',
  withCredentials:true, xsrfCookieName:'XSRF-TOKEN', xsrfHeaderName:'X-XSRF-TOKEN' })`.
  `withCredentials` sends the `JSESSIONID` cookie; the XSRF settings make Axios
  echo the CSRF cookie into the header on mutating requests.
- **Layout** (`src/layouts/MainLayout.vue`): `el-menu` with `router` mode; items
  guarded by `hasRole(...)`, `isStudent`, `isAdvisorOrAdmin`.
- **Views** (all under `src/views/`): `LoginView`, `DashboardView`,
  `NotFoundView`; admin (`Majors/Classes/Students/Representatives/Advisors/Users/CategoriesView`);
  org (`MyOrgView`, `BrowseCategoriesView`); application (`MyApplicationsView`);
  review (`FirstTierView`, `SecondTierView`); score (`BaseScoresView`,
  `DeductionsView`, `MyScoresView`); ranking (`RankingView`); report (`StatisticsView`).
- **API modules** (`src/api/`): `auth.js`, `org.js`, `users.js`, `categories.js`,
  `periods.js`, `applications.js`, `reviews.js`, `attachments.js`, `scores.js`,
  `deductions.js`, `ranking.js`, `report.js`. Each exports small functions that
  `unwrap` the Axios promise to `response.data`.
- **Evidence upload** uses `el-upload` with a custom `:http-request` that posts a
  `FormData` via `uploadAttachment`. **Download** opens `attachmentUrl(...)`
  (a same-origin GET) in a new tab, so the browser sends the session cookie.
- **Excel export** (`StatisticsView.doExport`) fetches a `blob`, then triggers a
  download with `URL.createObjectURL` + a synthetic anchor.

---

## 6. Login, authentication and authorization — the complete process

**Plain English:** the user logs in once; the server stores their identity in an
HTTP session (a `JSESSIONID` cookie); the browser attaches that cookie to every
later request; the server reloads the identity from the session each time and
checks the role before serving. A CSRF token protects the mutating requests.

**Technical detail, step by step:**

1. **Login** — `LoginView` calls `fetchCsrf()` on mount, then `POST /api/auth/login`
   with `{username, password}`. Axios attaches the `X-XSRF-TOKEN` header from the
   cookie.
2. **Parsing** — `SecurityConfig.filterChain` maps `/api/auth/login` to
   `JsonLoginFilter`. Its `attemptAuthentication` uses Jackson to read the body
   into `LoginRequest`, then builds a `UsernamePasswordAuthenticationToken` and
   calls `authenticationManager.authenticate(...)`.
3. **Verification** — Spring Boot wires a `DaoAuthenticationProvider` using
   `DatabaseUserDetailsService.loadUserByUsername` (which queries
   `auth/UserRepository.findByUsername` for the user + role codes) and the
   `BCryptPasswordEncoder` to compare the submitted password against
   `password_hash`. A bad password/username throws → `RestAuthFailureHandler`
   returns a generic **401 `{"error":"UNAUTHORIZED","message":"Invalid username or password"}`**.
4. **Session creation** — on success, `RestAuthSuccessHandler` writes the user's
   `CurrentUserResponse` as JSON. Because the filter's `SecurityContextRepository`
   is `HttpSessionSecurityContextRepository`, Spring saves the authenticated
   `SecurityContext` into the HTTP session, which emits the `Set-Cookie:
   JSESSIONID=...; HttpOnly` header.
5. **Later requests** — the `SecurityContext` filter (configured with the same
   session repository) reloads the context from the session; the
   `HttpStatusEntryPoint` returns 401 for unauthenticated API calls instead of a
   redirect.
6. **Authorization** — `authorizeHttpRequests`:
   - `/api/auth/login`, `/api/auth/csrf`, `/actuator/health`, `/error` → `permitAll`;
   - `/api/admin/**` → `hasRole("ADMINISTRATOR")` (i.e. `ROLE_ADMINISTRATOR`);
   - everything else → `authenticated()`.
   Finer checks (ownership, class scope, self-review, "advisor of this class")
   are done inside the services and surfaced as 403 via `GlobalExceptionHandler`.
7. **CSRF** — `CookieCsrfTokenRepository.withHttpOnlyFalse()` writes `XSRF-TOKEN`
   to a readable cookie; the `CsrfTokenRequestAttributeHandler` (non-XOR) keeps
   cookie and header values identical. `GET /api/auth/csrf` (`AuthController.csrf`)
   returns the token and, as a side effect, ensures the cookie is set.
8. **Logout** — `POST /api/auth/logout` invalidates the session and deletes
   `JSESSIONID` and `XSRF-TOKEN` cookies.

---

## 7. Exact request flow (frontend → backend → MySQL → back)

**Plain English:** the browser never talks to MySQL directly. It talks to the
Vue app's Axios layer, which talks to the Spring Boot API over one origin, which
talks to MySQL through JDBC, and the answer travels back as JSON.

**Technical detail, using "student lists their own applications" as the example:**

1. `MyApplicationsView.load()` calls `listMine()` from `api/applications.js`.
2. `listMine()` calls `http.get('/applications/mine')`; Axios sends
   `GET http://localhost:5173/api/applications/mine` with the `JSESSIONID` cookie
   (and, for mutating calls, the `X-XSRF-TOKEN` header).
3. The **Vite dev proxy** (`vite.config.js`: `'/api' → target
   'http://127.0.0.1:8080', changeOrigin:true`) forwards it to Spring Boot,
   preserving the path.
4. Spring's `DispatcherServlet` routes to `ApplicationController.listMine()`,
   which calls `SecurityUtils.currentUser().getId()` — this is available because
   the `SecurityContext` was reloaded from the session by the security filter.
5. `ApplicationService.listMine(studentId)` calls
   `ApplicationRepository.findByStudent(studentId)`, which runs a parameterised
   `SELECT ... FROM bonus_applications a JOIN student_profiles ... WHERE a.student_id = ?`
   via `JdbcTemplate`.
6. HikariCP (the connection pool) executes it on MySQL over
   `jdbc:mysql://127.0.0.1:3306/student_evaluation` as the `evaluation_app` user.
7. `RowMapper` maps each `ResultSet` row to a `BonusApplication` record; the list
   is serialised to JSON by Jackson and returned as HTTP 200.
8. Axios resolves `response.data` to the array; Vue's reactivity re-renders the
   `<el-table>`.

The same path applies to every endpoint; only the controller, service method,
and SQL differ.

---

## 8. Student application & two-level approval workflow

**Plain English:** a student drafts an application, attaches evidence, submits it.
The class representative approves/rejects/returns it (tier 1). If approved, the
advisor confirms the final points, rejects, or returns it (tier 2). A returned
application goes back to the student for edits and resubmission, creating a new
revision. Every decision is recorded permanently.

**Technical detail:**

- **Create**: `ApplicationService.create` → status `DRAFT`.
- **Edit/submit/delete**: only in `EDITABLE_STATUSES = {DRAFT, RETURNED_TO_STUDENT}`.
- **Submit**: `DRAFT → PENDING_FIRST_REVIEW`; `RETURNED_TO_STUDENT →
  PENDING_FIRST_REVIEW` with `revision_no + 1`.
- **Tier 1** (`ReviewService.firstTierReview`): only a user assigned as that
  class's representative, excluding their own applications, for students in their
  class, and only when status is `PENDING_FIRST_REVIEW`. Decisions:
  `APPROVE → PENDING_SECOND_REVIEW`, `REJECT → REJECTED`, `RETURN → RETURNED_TO_STUDENT`.
- **Tier 2** (`applySecondTierDecision`): only an advisor assigned to the
  student's class, only when status is `PENDING_SECOND_REVIEW`. Decisions:
  `CONFIRM → APPROVED` (with required `confirmedPoints >= 0`), `REJECT → REJECTED`,
  `RETURN → RETURNED_TO_STUDENT`.
- **Batch**: `batchSecondTierReview` loops `applySecondTierDecision` inside one
  `@Transactional` method, so a batch is all-or-nothing.
- **Concurrency**: every transition is
  `UPDATE bonus_applications SET status=?, approved_points=?, version=version+1
  WHERE id=? AND version=?`. If the version has changed, 0 rows update →
  `ConflictException` → HTTP **409**.
- **Audit**: `review_records` is append-only; the UNIQUE
  `(application_id, revision_no, review_tier)` prevents a second decision at the
  same tier for the same revision.
- **Effect on score**: only `APPROVED` applications with `approved_points`
  contribute (see section 9).

---

## 9. Scoring & ranking — exact implementation, tie handling, edge cases

**Plain English:** `Total = Base + Approved Bonus − Confirmed Deductions`. The
SQL computes all three parts per student in one query; Java then sorts and
assigns ranks. Equal totals share a rank.

**Technical detail** (`scoring/ScoreRepository` + `ScoreService`):

- **SQL** (`ScoreRepository.SELECT`): from `student_profiles`, LEFT JOIN
  `base_scores` on `(student_id, period_id)`, and LEFT JOIN two aggregate
  subqueries — one summing `approved_points` of `bonus_applications` with
  `status='APPROVED'`, one summing `points` of `deduction_records` with
  `status='CONFIRMED'`. `COALESCE` turns missing values into `0`.
- **Total** is computed in the `RowMapper`:
  `total = (base ?? 0) + (bonus ?? 0) − (deduction ?? 0)` using `BigDecimal`.
- **Scope**: `computeForClasses(classIds, periodId)` for advisors (IN-clause
  placeholders), `computeAll(periodId)` for admins, `computeForStudent(...)` for
  a single student.
- **Sort** (`ScoreService.rank`): `Comparator.comparing(total).reversed()
  .thenComparing(studentNumber)` — deterministic order even for ties.
- **Rank assignment** (standard competition ranking, "1224" style): iterate the
  sorted list; when the total differs from the previous, set `rank = position`;
  otherwise keep the previous rank. Two students tied at 90 both get rank 1, the
  next (80) gets rank 3 (position 3), not 2.
- **Edge cases**:
  - A student with **no base score yet** gets a `null` base → treated as 0 in the
    total (visible as `—` in the UI).
  - **Zero students** → empty ranking; statistics return `average = 0` (guarded
    by `n == 0`).
  - **Negative totals** are possible only if confirmed deductions exceed
    base+bonus (allowed; ranking simply orders them).
  - **Students** calling the full ranking get `AccessDeniedException` (403); they
    use `/api/ranking/mine` for their own total.
- **Verified live**: student 4 → `103.00 = 90.00 (base) + 15.00 (bonus) − 2.00 (deduction)`, rank 1.

---

## 10. File upload security and validation

**Plain English:** students attach evidence (PDF/images/Office docs). The server
never trusts the client's filename, restricts the type and size, and only serves
files back from the controlled upload directory.

**Technical detail** (`attachment/AttachmentService`):

1. **Owner + state check**: only the application owner can upload, and only while
   the application is not finalised (`APPROVED`/`REJECTED` are in `FINAL_STATUSES`).
2. **Empty / size check**: `file.isEmpty()` → 400; `file.getSize() >
   MAX_SIZE_BYTES` (5 MB) → 400. (Spring's own `multipart.max-file-size` is 10 MB,
   so the app-level 5 MB limit fires first with a clean 400.)
3. **Type allowlist**: `ALLOWED_TYPES` maps `application/pdf`, `image/jpeg`,
   `image/png`, `application/msword`, the two Office Open XML types, and the two
   Excel types to their extensions. Unknown types → 400.
4. **Path-traversal protection**: the stored name is
   `UUID.randomUUID() + extension` — the client-supplied `original_filename` is
   stored only as metadata and never used on disk. The file is written to
   `<upload-dir>/attachments/<uuid>`.
5. **Download**: `storage_path` is read from the DB (server-controlled), resolved
   with `root.resolveSibling(storagePath).normalize()`, and re-checked with
   `file.startsWith(root)` before streaming — so even a tampered DB row cannot
   escape the upload root.
6. **Delete**: removes the DB row and best-effort deletes the file, again after
   the same path-containment check.
7. **Known enhancement (documented in TESTING.md)**: the current check is
   content-type + size + extension; deep magic-byte (file-signature) inspection
   is a noted possible hardening step.

---

## 11. Automated tests — categories, what they check, why they matter

**Plain English:** two layers. Fast JUnit tests pin the business rules in
isolation (no database); bash/curl suites exercise the real HTTP + database
stack end to end.

**Technical detail:**

- **JUnit 5 + Mockito** (41 tests, `backend/src/test`, run by `mvn test`):
  - `ApplicationServiceTest` (11) — state machine, authorization, optimistic
    locking. *Why it matters*: proves the workflow cannot be skipped or done by
    the wrong person without a database.
  - `ReviewServiceTest` (11) — tier transitions, self-review/wrong-class guards,
    CONFIRM-requires-points, batch. *Why*: pins the most security-sensitive logic.
  - `ScoreServiceTest` (3) — sort order and competition tie-ranking. *Why*: the
    ranking formula is the core deliverable.
  - `ReportServiceTest` (1) — statistics aggregation. *Why*: the export must match
    the on-screen numbers.
  - `CategoryServiceTest` (7) — category/rule CRUD guards and cap (`max_score`)
    validation. *Why*: the evaluation rules are configurable, not hardcoded.
  - `DeductionServiceTest` (8) — deduction authorisation and confirm/reject state
    machine. *Why*: only CONFIRMED deductions may affect a total.
- **Integration suites** (`scripts/integration-tests/*.sh`, ~168 assertions) —
  bash + `curl`, driving real session+CSRF requests against MySQL. Suites:
  `org`, `user`, `profile`, `category`, `app`, `review`, `attachment`, `score`,
  `ranking`, `report`, plus `cap` (CR-6A), `timeline` (CR-6B) and
  `major_ranking`. They assert HTTP status codes and response bodies
  (e.g. `103.00` total, `PK` magic bytes for `.xlsx`).

---

## 12. The four documented bugs — cause, fix, verification

All four are recorded in `docs/AI_USAGE_LOG.md` with commit references.

### Bug 3.1 — "login returns 200 but every later request is 401"

- **Symptom**: `POST /api/auth/login` → 200, but `GET /api/auth/me` → 401; no
  `Set-Cookie: JSESSIONID`.
- **Cause**: Spring Security 6 defaults to a request-scoped `SecurityContextRepository`;
  the custom `JsonLoginFilter` never saved the `SecurityContext` to the session.
- **Fix**: explicitly use `HttpSessionSecurityContextRepository` on both the
  login filter and the `.securityContext(...)` chain.
- **Verified**: login → 200 + HttpOnly `JSESSIONID`; `/me` → 200; wrong password
  → 401; no session → 401; missing CSRF → 403; logout → 200 then 401.

### Bug 3.2 — "creating a user returned 409 instead of 201"

- **Symptom**: `POST /api/admin/users` → 409, no user created.
- **Cause**: `SimpleJdbcInsert` without `usingColumns(...)` generated an INSERT
  over all columns, binding `NULL` to `enabled`/`created_at`/`updated_at`,
  violating NOT NULL.
- **Fix**: explicit `.usingColumns(...)` on every insert (users, majors, classes).
- **Verified**: create → 201, duplicate → 409, reset-password then login → 200,
  disable → login 401, delete → 204.

### Bug 3.3 — "unit tests failed on first `mvn test`"

- **Symptom**: `BadRequestException` in submit tests; `UnsupportedOperationException`
  from `List.sort` in the ranking test.
- **Cause** (two mistakes in the AI-written tests): (1) two separate
  `when(repo.findById(5L))` stubs — the second silently overrode the first;
  (2) the ranking test stubbed an immutable `List.of(...)` but `ScoreService.rank`
  sorts in place (valid only for the mutable `ArrayList` the real repo returns).
- **Fix**: Mockito consecutive stubbing `thenReturn(a, b)`; wrap test data in
  `new ArrayList<>(...)`.
- **Verified**: `mvn test` and `mvn package` → 26 tests, 0 failures.

### Bug 3.4 — "major-ranking integration test failed with status 000"

- **Symptom**: two assertions in `major_ranking_test.sh` returned HTTP status
  `000` (curl never reached the server).
- **Cause**: the script's `st()` helper accepts only a URL, but two calls passed
  an extra `GET` argument, so the helper built an invalid URL such as
  `http://127.0.0.1:8080GET/api/...`.
- **Fix**: removed the stray `GET` argument from the two calls.
- **Verified**: re-ran the suite → `RESULT: 5 passed, 0 failed`.

---

## 13. Potential instructor questions (with exact source references)

| Question | Answer (point at the file) |
|----------|----------------------------|
| Why session instead of JWT? | `config/SecurityConfig` — session + CSRF is browser-native; `JSESSIONID` is HttpOnly. |
| How is the login JSON parsed? | `security/JsonLoginFilter.attemptAuthentication` reads `LoginRequest` via Jackson. |
| Where is the password checked? | `security/DatabaseUserDetailsService` + `BCryptPasswordEncoder` (bean in `SecurityConfig`). |
| How do you stop a student approving themselves? | `ReviewService.firstTierReview` (`app.studentId().equals(reviewerId)`), and `firstTierQueue` filters own rows. |
| How is a double approval prevented? | UNIQUE `(application_id, revision_no, review_tier)` in `schema.sql` + `version` guard in `ApplicationRepository.transition`. |
| Why does only APPROVED bonus count? | `ScoreRepository.SELECT` subquery filters `status='APPROVED'`; deductions `status='CONFIRMED'`. |
| How are ties ranked? | `ScoreService.rank` — competition ranking; see section 9. |
| How is SQL injection prevented? | every query uses `JdbcTemplate` `?` placeholders (e.g. `UserRepository.findByUsername`). |
| How are uploads protected? | `AttachmentService` — allowlist, 5 MB, UUID names, path re-check. |
| Why no DDL rights for the app account? | `database/setup.sh` grants only `SELECT/INSERT/UPDATE/DELETE`. |
| How do you know the tests are real? | `mvn test` (41) + `scripts/integration-tests`; every result in `docs/TESTING.md`. |
| How does the per-category cap work (CR-6A)? | `ScoreRepository.SELECT` — `LEAST(raw, COALESCE(cat.max_score, raw))` per category; `NULL` cap = uncapped. |
| How is a resubmission tracked (CR-6B)? | `ApplicationService.submit` inserts an `application_events` row; `ReviewService.timeline` merges events + reviews. |
| How do class and major ranking differ? | `computeForClasses` vs `computeForMajor` — same capped query, different grouping (`classes.major_id`). |
| What is `version` for? | optimistic locking — `WHERE version = ?`, 0 rows → HTTP 409. |
| Where does the CSRF cookie come from? | `SecurityConfig` `CookieCsrfTokenRepository.withHttpOnlyFalse()`; `AuthController.csrf`. |

---

## 14. Beginner-friendly vs technically detailed — one-line summary per layer

| Layer | Plain English | Technical detail |
|-------|---------------|------------------|
| Frontend | The screens the user sees | Vue 3 SFCs, `el-*` components, Vue Router + reactive `authState` |
| API client | The frontend's "phone line" to the server | one Axios instance (`api/http.js`) with cookie + CSRF wiring |
| Controllers | The "reception desk" that receives HTTP calls | `@RestController` methods mapping URL+verb → service |
| Services | The business rules | `@Service` classes; `@Transactional`; authorisation checks; state machine |
| Repositories | The "filing cabinet" that reads/writes rows | `JdbcTemplate` + `SimpleJdbcInsert` + `RowMapper` over parameterised SQL |
| Database | The durable storage | 17 MySQL tables with FKs, UNIQUEs, CHECKs, indexes |
| Security | The guards at every door | Spring Security filter chain, session repo, BCrypt, CSRF |

---

## 15. Midterm changes (added 2026-12-21 → 2026-12-22)

Three features were added after the midterm review to close the gaps against the
advanced-level brief. Each is a non-destructive migration, covered by a dedicated
integration suite, and committed incrementally.

### 15.1 CR-6A — per-category bonus cap

- **Change**: `evaluation_categories` gained `max_score DECIMAL(10,2) NULL` (a
  `NULL` cap means uncapped). The scoring query aggregates approved points per
  category and applies `LEAST(raw, COALESCE(cat.max_score, raw))`.
- **Migration**: `database/migrations/20261221_add_category_max_score.sql`
  (ALTER only, no DROP).
- **UI**: `CategoriesView.vue` (cap toggle + Max Score column); `MyScoresView.vue`
  shows Bonus (Raw) vs Bonus (Capped) with a warning when a cap truncates.
- **Verification**: `cap_test.sh` (8/8); unit `CategoryServiceTest`.

### 15.2 CR-6B — resubmission audit trail

- **Change**: new append-only `application_events` table records every submission
  with `action` (`SUBMITTED` / `RESUBMITTED`), `actor_id`, `revision_no` and
  `occurred_at`. `ApplicationService.submit` writes the event in the same
  transaction as the state change; `GET /api/applications/{id}/timeline` merges
  events with `review_records` into one chronological `TimelineEvent` list.
- **Migration**: `database/migrations/20261222_add_application_events.sql`
  (CREATE TABLE only).
- **UI**: `MyApplicationsView.vue` History button → `el-timeline` drawer.
- **Verification**: `timeline_test.sh` (9/9).

### 15.3 Ranking by class **and** by major

- **Change**: `ScoreRepository.computeForMajor` + `ScoreService.majorRanking` +
  `GET /api/ranking/major` + read-only `GET /api/majors`. Least-privilege access:
  admin any major, advisor only their own majors, others 403.
- **UI**: `RankingView.vue` tabs (Class Ranking / Major Ranking).
- **Verification**: `major_ranking_test.sh` (5/5).

All three reuse the existing capped `ScoreRepository.SELECT`, so a student's total
is identical across class ranking, major ranking, statistics and the Excel export.

---

*This walkthrough describes the implementation as committed at the time of
writing. It does not modify any source file.*
