#!/usr/bin/env bash
# One-time database setup for the Student Evaluation System.
#
# Run this ONCE as your MySQL administrator (default: root):
#
#     bash database/setup.sh [admin_user]
#
# It performs, in a single TCP (127.0.0.1:3306) MySQL session:
#   1. creates the student_evaluation database,
#   2. creates the least-privilege evaluation_app user (DML only, no DDL),
#   3. runs schema.sql (16 tables) and seed.sql (reference data).
#
# The application password is read from backend/config/application-local.properties
# (which is excluded from Git), so it never appears in this script or the repo.
set -euo pipefail

ADMIN_USER="${1:-root}"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PW="$(grep -m1 '^spring.datasource.password=' "$ROOT_DIR/backend/config/application-local.properties" | cut -d= -f2-)"

if [ -z "$PW" ]; then
  echo "ERROR: spring.datasource.password missing in backend/config/application-local.properties" >&2
  exit 1
fi

{
  echo "CREATE DATABASE IF NOT EXISTS student_evaluation CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
  echo "CREATE USER IF NOT EXISTS 'evaluation_app'@'127.0.0.1' IDENTIFIED BY '$PW';"
  echo "CREATE USER IF NOT EXISTS 'evaluation_app'@'localhost' IDENTIFIED BY '$PW';"
  echo "GRANT SELECT, INSERT, UPDATE, DELETE ON student_evaluation.* TO 'evaluation_app'@'127.0.0.1';"
  echo "GRANT SELECT, INSERT, UPDATE, DELETE ON student_evaluation.* TO 'evaluation_app'@'localhost';"
  echo "FLUSH PRIVILEGES;"
  cat "$ROOT_DIR/database/schema.sql"
  cat "$ROOT_DIR/database/seed.sql"
} | mysql -h127.0.0.1 -P3306 -u "$ADMIN_USER" -p

echo "Setup complete. The application user 'evaluation_app' can now connect."
