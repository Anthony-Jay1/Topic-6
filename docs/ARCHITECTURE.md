# Architecture & Technical Design

This document explains the system architecture, data model, workflow and
security design so that any file can be opened and explained line by line.

## 1. System overview

```
┌──────────────┐   /api (HTTP, JSON)    ┌──────────────────────────────┐
│  Vue 3 SPA   │ ─────────────────────▶ │  Spring Boot (Java 25)        │
│  Element Plus│  session cookie +      │  Spring Security (session+CSRF)│
│  Axios       │  X-XSRF-TOKEN header   │  Spring JDBC (JdbcTemplate)    │
└──────────────┘                        └───────────────┬──────────────┘
        ▲  Vite proxy /api → 8080                        │ JDBC over 127.0.0.1:3306
        └────────────────────────────────────────────┐   │
                                                     ▼   ▼
                                            ┌────────────────────┐   ┌──────────────┐
                                            │  MySQL 9.x          │   │ local uploads/│
                                            │  (evaluation_app)   │   │ (attachments) │
                                            └────────────────────┘   └──────────────┘
```

- The Vue SPA and the Spring Boot API share one origin in development through
  the Vite dev-server proxy, so the `JSESSIONID` (HttpOnly) and `XSRF-TOKEN`
  cookies flow naturally.
- The backend is organised by **feature packages** (one package per module),
  each with its own record types, repository, service and controller(s).

## 2. Entity-relationship diagram (17 tables)

```mermaid
erDiagram
    roles ||--o{ user_roles : "grants"
    users ||--o{ user_roles : "has"
    majors ||--o{ classes : "contains"
    users ||--o| student_profiles : "profile"
    classes ||--o{ student_profiles : "enrolls"
    users ||--o{ representative_assignments : "is rep of"
    classes ||--o{ representative_assignments : "has"
    users ||--o{ advisor_assignments : "advises"
    classes ||--o{ advisor_assignments : "has"
    evaluation_categories ||--o{ scoring_rules : "defines"
    users ||--o{ bonus_applications : "submits"
    evaluation_periods ||--o{ bonus_applications : "scoped by"
    scoring_rules ||--o{ bonus_applications : "applied via"
    bonus_applications ||--o{ application_attachments : "evidence"
    bonus_applications ||--o{ review_records : "audited by"
    users ||--o{ review_records : "reviews"
    bonus_applications ||--o{ application_events : "submit/resubmit"
    users ||--o{ application_events : "acted"
    student_profiles ||--o{ base_scores : "has"
    evaluation_periods ||--o{ base_scores : "scoped by"
    student_profiles ||--o{ deduction_records : "has"
    evaluation_categories ||--o{ deduction_records : "categorises"

    roles {
        bigint id PK
        varchar code UK
        varchar name
    }
    users {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar full_name
        boolean enabled
    }
    bonus_applications {
        bigint id PK
        bigint student_id FK
        bigint period_id FK
        bigint rule_id FK
        decimal requested_points
        decimal approved_points
        varchar status
        int revision_no
        bigint version
    }
    review_records {
        bigint id PK
        bigint application_id FK
        bigint reviewer_id FK
        int revision_no
        int review_tier
        varchar decision
        decimal confirmed_points
    }
    application_events {
        bigint id PK
        bigint application_id FK
        bigint actor_id FK
        varchar action
        int revision_no
        timestamp occurred_at
    }
```

Key integrity rules are enforced in the database, not just in code:

- `uq_review_revision_tier` — at most one decision per (application, revision, tier),
  so an application cannot be approved twice at the same tier.
- `chk_review_tier_decision` — tier 1 may only `APPROVE/REJECT/RETURN`; tier 2 only
  `CONFIRM/REJECT/RETURN`.
- `uq_student_period_base` — one base score per (student, period).
- `chk_deduction_confirmation` — a `CONFIRMED` deduction must record `confirmed_by`
  and `confirmed_at`.
- `chk_category_max_score` — a category's optional bonus cap, if set, must be `>= 0`.
- `chk_event_action` / `chk_event_revision` — `application_events.action` is one of
  `SUBMITTED`/`RESUBMITTED` and `revision_no >= 1`.

## 3. Application state machine

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> PENDING_FIRST_REVIEW : student submit
    PENDING_FIRST_REVIEW --> PENDING_SECOND_REVIEW : rep APPROVE
    PENDING_FIRST_REVIEW --> REJECTED : rep REJECT
    PENDING_FIRST_REVIEW --> RETURNED_TO_STUDENT : rep RETURN
    PENDING_SECOND_REVIEW --> APPROVED : advisor CONFIRM (+ points)
    PENDING_SECOND_REVIEW --> REJECTED : advisor REJECT
    PENDING_SECOND_REVIEW --> RETURNED_TO_STUDENT : advisor RETURN
    RETURNED_TO_STUDENT --> PENDING_FIRST_REVIEW : student resubmit
    APPROVED --> [*]
    REJECTED --> [*]
```

Rules implemented in `ApplicationService` and `ReviewService`:

- A student can only edit/delete a `DRAFT` (or edit a `RETURNED_TO_STUDENT`) application.
- A reviewer cannot act on an application they themselves submitted (self-review guard).
- A class representative can only review applications from their own class; an advisor
  only from classes they are assigned to.
- Every transition is guarded by `WHERE version = ?` (optimistic locking). A
  concurrent change returns 0 rows and is surfaced as HTTP 409.
- Only `APPROVED` bonus points and `CONFIRMED` deductions enter the total.

## 4. Score calculation

```
Total = Base Score + Σ per-category capped(APPROVED bonus) − Σ(CONFIRMED deduction points)
```

Each student's approved bonus points are summed per category and capped by that
category's optional `max_score` (`LEAST(raw, COALESCE(max_score, raw))`); a `NULL`
cap means uncapped. This runs in one SQL query (`ScoreRepository.SELECT`) that
left-joins `student_profiles` with per-period aggregates of `bonus_applications`
(`status = 'APPROVED'`) and `deduction_records` (`status = 'CONFIRMED'`). The same
capped query powers class ranking, major ranking, statistics and the Excel export,
so a student's total is identical in every view.

## 5. Backend module map

| Package | Responsibility | Key files |
|---------|----------------|-----------|
| `security` | JSON login, session + CSRF, user details | `SecurityConfig`, `JsonLoginFilter`, `AppUserDetails`, `SecurityUtils` |
| `auth` | `/auth/csrf`, `/auth/me` | `AuthController` |
| `org` | majors, classes, students, assignments, my-org, scoped student lookup, read-only major list | `OrgAdminController`, `AssignmentAdminController`, `MyOrgController`, `StudentLookupController`, `OrgReadController` |
| `user` | user accounts & roles | `UserAdminController`, `RoleController` |
| `category` | evaluation categories & scoring rules (incl. per-category cap) | `CategoryAdminController`, `CategoryController` |
| `period` | evaluation periods | `PeriodController` |
| `application` | bonus applications, lifecycle & submission events | `ApplicationService`, `ApplicationController` |
| `review` | two-tier review, audit trail & merged timeline | `ReviewService`, `ReviewController` |
| `attachment` | evidence upload/download | `AttachmentService`, `AttachmentController` |
| `basescore` | base score entry | `BaseScoreService`, `BaseScoreController` |
| `deduction` | deduction entry & confirmation | `DeductionService`, `DeductionController` |
| `scoring` | totals, class & major ranking | `ScoreService`, `ScoreController` |
| `report` | statistics & Excel export | `ReportService`, `ReportController` |
| `exception` | consistent JSON errors | `GlobalExceptionHandler`, `ApiError` |
| `bootstrap` | idempotent demo accounts | `DemoDataInitializer` |

## 6. Security design

- **Authentication**: session-based (`JSESSIONID`, HttpOnly) via an explicit
  `HttpSessionSecurityContextRepository`; a custom `JsonLoginFilter` logs users in
  from a JSON body and returns the current user.
- **Password storage**: BCrypt (`BCryptPasswordEncoder`). No plaintext passwords,
  no password hashes are ever returned by any endpoint.
- **CSRF**: `CookieCsrfTokenRepository.withHttpOnlyFalse()` + the non-XOR
  `CsrfTokenRequestAttributeHandler`; Axios echoes the `XSRF-TOKEN` cookie as the
  `X-XSRF-TOKEN` header on every mutating request.
- **Authorisation**: `anyRequest().authenticated()`; `/api/admin/**` requires
  `ROLE_ADMINISTRATOR`. Finer-grained checks (class scope, ownership, self-review)
  are enforced in the services and mapped to HTTP 403 by `GlobalExceptionHandler`.
- **Data isolation**: every list/queue query is scoped by the caller's assigned
  class(es); no endpoint exposes a cross-class view unless the caller is an admin.
- **SQL injection**: all data access uses `JdbcTemplate` with `?` parameter
  placeholders (no string concatenation of user input).
- **File uploads**: content-type allowlist, 5 MB limit, server-generated UUID
  filenames (path-traversal safe), and download re-verifies the stored path stays
  inside the upload root.
- **Least privilege**: the app connects as `evaluation_app` with only DML rights
  on one database; secrets live in a git-ignored `application-local.properties`.
