# Student Comprehensive Evaluation & Conduct Credit Management System

An Advanced-level individual software engineering project (Topic 6). A university
platform that digitises student comprehensive evaluation and conduct-credit
management: academic base scores, student bonus-point applications, disciplinary
deductions, supporting evidence, two-level approval, automated score calculation,
class/major rankings and evaluation reports.

## Technology stack

| Layer    | Technology |
|----------|------------|
| Frontend | Vue 3, Vite, Element Plus, Vue Router, Axios, ECharts |
| Backend  | Java 25, Spring Boot 3.5.16, Spring Security, Spring JDBC |
| Database | MySQL 9.x (17 tables) |
| Reports  | Apache POI (`.xlsx`) |
| Storage  | Local filesystem for supporting attachments |

## Features

- **Four roles** with role-based access control and class-level data isolation:
  Student, Class Representative, Advisor/Instructor, Administrator.
- **Organization management**: majors, classes, student profiles, class
  representatives, advisors.
- **Configurable evaluation**: categories and scoring rules (not hardcoded).
- **Bonus applications** with a strict state machine:
  `DRAFT → PENDING_FIRST_REVIEW → PENDING_SECOND_REVIEW → APPROVED/REJECTED`,
  plus `RETURNED_TO_STUDENT` for rework.
- **Two-tier review** (class rep, then advisor) with batch review, optimistic
  locking, self-review prevention and an immutable audit trail.
- **Resubmission audit trail** (CR-6B): every submit/resubmit event records its
  actor, revision and timestamp, and is merged with the review history into one
  chronological timeline.
- **Base scores** and **disciplinary deductions** (only confirmed deductions count).
- **Per-category bonus caps** (CR-6A): each category can cap its approved bonus
  points; a `NULL` cap means uncapped, and the raw vs. capped split is surfaced.
- **Automated scoring & ranking**:
  `Total = Base + Capped Approved Bonus − Confirmed Deductions`, with competition
  ranking at both **class and major** level.
- **Statistics and Excel export** (`.xlsx`, not CSV).
- **Evidence attachments** with content-type allowlist, size limit and
  path-traversal protection.
- **Security**: BCrypt password hashing, parameterised SQL, backend authorisation,
  class isolation, session + CSRF protection, least-privilege database account,
  secrets excluded from Git.

## Documentation

| Document | Purpose |
|----------|---------|
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | ERD, workflow, module map, security design |
| [`docs/REQUIREMENTS.md`](docs/REQUIREMENTS.md) | Requirements traceability against the brief |
| [`docs/TESTING.md`](docs/TESTING.md) | Test cases and recorded results |
| [`docs/AI_USAGE_LOG.md`](docs/AI_USAGE_LOG.md) | Honest record of AI assistance and AI-generated bugs |
| [`docs/TECHNICAL_WALKTHROUGH.md`](docs/TECHNICAL_WALKTHROUGH.md) | Source-accurate walkthrough of every table, class, method and flow |
| [`docs/DEFENSE_GUIDE.md`](docs/DEFENSE_GUIDE.md) | Live demo script, walkthrough pointers and defense Q&A |
| [`docs/FINAL_REPORT.md`](docs/FINAL_REPORT.md) | Complete final report |

## Prerequisites

- JDK 25, Maven 3.9+, Node.js 20+, npm
- MySQL 8+ / 9.x running locally

## 1. Create the database (run once)

The one-time setup script creates the database, the least-privilege app account,
and loads the schema and seed data:

```bash
cd database
bash setup.sh
```

`setup.sh` will ask for your MySQL admin password privately and then:

1. create the `student_evaluation` database,
2. create the dedicated `evaluation_app` user with **only** `SELECT/INSERT/UPDATE/DELETE`
   (no `root`, no DDL rights),
3. run `schema.sql` (idempotent, 17 tables) and `seed.sql` (reference data).

> The application itself never connects as `root`; it uses `evaluation_app`
> over `127.0.0.1:3306`.

## 2. Configure the local secret

Create `backend/config/application-local.properties` (already git-ignored):

```properties
spring.datasource.password=<the evaluation_app password>
```

## 3. Run the backend

```bash
cd backend
mvn spring-boot:run
```

The backend listens on `http://127.0.0.1:8080`. `GET /actuator/health` reports
`{"status":"UP"}` when the database connection succeeds.

## 4. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. The Vite dev server proxies `/api` requests to the
backend, keeping a single origin so the session cookie and CSRF token work.

## 5. Run the automated tests

```bash
cd backend
mvn test        # 41 unit tests (service logic)
mvn package     # tests + bootable jar
```

## Demo accounts (created automatically on first boot)

| Role                | Username   | Password      |
|---------------------|------------|---------------|
| Administrator       | `admin`    | `Admin@123`   |
| Advisor/Instructor  | `advisor`  | `Advisor@123` |
| Class Representative| `rep`      | `Rep@123`     |
| Student             | `student`  | `Student@123` |

## Project layout

```
student-evaluation-system-v2/
├── database/            # schema.sql, seed.sql, setup.sh
├── backend/             # Spring Boot application
│   ├── config/          # git-ignored local secrets
│   ├── src/main/java/com/example/studentevaluation/
│   │   ├── auth/  security/  exception/  bootstrap/
│   │   ├── org/  user/  category/  period/
│   │   ├── application/  review/  attachment/
│   │   ├── basescore/  deduction/  scoring/  report/
│   └── src/test/java/   # unit tests
├── frontend/            # Vue 3 + Element Plus SPA
├── presentation/        # final defense slide deck (.pptx)
└── docs/                # architecture, requirements, testing, defense notes
```
