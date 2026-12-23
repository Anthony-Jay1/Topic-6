# Integration test scripts

Bash + `curl` scripts that exercise the real HTTP API (session auth + CSRF) against
a running backend and MySQL database. They use the demo accounts and seeded
reference data, and print a `PASS`/`FAIL` line per assertion with a final count.

## Running

1. Start the backend (`cd backend && mvn spring-boot:run`) and ensure it is healthy.
2. From this directory, run any suite:

```bash
# auth is verified inside each suite's login step (no standalone auth_test.sh)
bash org_test.sh         # majors & classes (10 assertions)
bash user_test.sh        # user accounts & roles (12 assertions)
bash profile_test.sh     # student profiles & assignments (15 assertions)
bash category_test.sh    # categories & scoring rules (11 assertions)
bash app_test.sh         # bonus application lifecycle (9 assertions)
bash review_test.sh      # two-tier review workflow (24 assertions)
bash attachment_test.sh  # evidence upload/download (17 assertions)
bash score_test.sh       # base scores & deductions (20 assertions)
bash ranking_test.sh     # totals & ranking (12 assertions)
bash report_test.sh      # statistics & Excel export (16 assertions)
bash cap_test.sh         # CR-6A per-category bonus cap (8 assertions)
bash timeline_test.sh    # CR-6B submit/resubmit timeline (9 assertions)
bash major_ranking_test.sh  # ranking by major (5 assertions)
```

These suites mutate data in the database (they create applications, reviews,
scores, etc.), so they are intended for a development database. They were the
primary verification method during development, alongside the JUnit unit tests
in `backend/src/test/java`.
