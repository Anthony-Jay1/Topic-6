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
| Database | MySQL 9.x |
| Reports  | Apache POI (`.xlsx`) |
| Storage  | Local filesystem for supporting attachments |

## Prerequisites

- JDK 25, Maven 3.9+, Node.js 20+, npm
- MySQL 8+ / 9.x running locally

## 1. Create the database (run once, as your MySQL admin)

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
```

`schema.sql` is idempotent (drops and recreates the 16 application tables).
`seed.sql` inserts reference data (roles, categories, scoring rules, majors,
classes, one evaluation period).

> The application connects with a **dedicated, least-privilege** database user
> (`evaluation_app`) that only has `SELECT/INSERT/UPDATE/DELETE` — never `root`,
> and no DDL rights. Create that user once (substitute your own password):

```sql
CREATE USER IF NOT EXISTS 'evaluation_app'@'localhost' IDENTIFIED BY '<password>';
CREATE USER IF NOT EXISTS 'evaluation_app'@'127.0.0.1' IDENTIFIED BY '<password>';
GRANT SELECT, INSERT, UPDATE, DELETE ON student_evaluation.* TO 'evaluation_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON student_evaluation.* TO 'evaluation_app'@'127.0.0.1';
FLUSH PRIVILEGES;
```

## 2. Configure the local secret

Create `backend/config/application-local.properties` (it is already git-ignored):

```properties
spring.datasource.password=<the evaluation_app password>
```

## 3. Run the backend

```bash
cd backend
mvn spring-boot:run
```

The backend listens on `http://127.0.0.1:8080`. The `/actuator/health` endpoint
reports `{"status":"UP"}` when the database connection succeeds.

## 4. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

The Vite dev server proxies `/api` requests to the backend, keeping a single
origin so session cookies and CSRF tokens work correctly.

## Demo accounts (created automatically on first boot)

| Role                | Username   | Password     |
|---------------------|------------|--------------|
| Administrator       | `admin`    | `Admin@123`  |
| Advisor/Instructor  | `advisor`  | `Advisor@123`|
| Class Representative| `rep`      | `Rep@123`    |
| Student             | `student`  | `Student@123`|

## Project layout

```
student-evaluation-system-v2/
├── database/            # schema.sql, seed.sql
├── backend/             # Spring Boot application
│   ├── config/          # git-ignored local secrets
│   └── src/main/java/com/example/studentevaluation/
└── frontend/            # Vue 3 + Element Plus SPA
```
