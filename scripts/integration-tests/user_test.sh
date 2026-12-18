#!/usr/bin/env bash
set -u
BASE=http://127.0.0.1:8080

curl -s --retry 40 --retry-delay 1 --retry-connrefused -o /dev/null -w "health: %{http_code}\n" "$BASE/actuator/health"

# login admin
rm -f /tmp/cj_admin.txt
curl -s -c /tmp/cj_admin.txt "$BASE/api/auth/csrf" > /dev/null
XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' /tmp/cj_admin.txt | head -1)
curl -s -b /tmp/cj_admin.txt -c /tmp/cj_admin.txt -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $XSRF" \
  -d '{"username":"admin","password":"Admin@123"}' "$BASE/api/auth/login" > /dev/null

req() {
  local method="$1" path="$2" body="${3:-}"
  local args=(-s -b /tmp/cj_admin.txt -c /tmp/cj_admin.txt -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $XSRF" -X "$method")
  if [ -n "$body" ]; then args+=(-d "$body"); fi
  curl "${args[@]}" "$BASE$path" -w " [%{http_code}]\n"
}

do_login() {
  local u="$1" p="$2"
  rm -f "/tmp/cj_$u.txt"
  curl -s -c "/tmp/cj_$u.txt" "$BASE/api/auth/csrf" > /dev/null
  local x
  x=$(awk '$6=="XSRF-TOKEN"{print $7}' "/tmp/cj_$u.txt" | head -1)
  curl -s -b "/tmp/cj_$u.txt" -c "/tmp/cj_$u.txt" -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $x" \
    -d "{\"username\":\"$u\",\"password\":\"$p\"}" "$BASE/api/auth/login" -w " [%{http_code}]\n"
}

echo "=== 1. list roles ==="; req GET /api/admin/roles
echo "=== 2. list users ==="; req GET /api/admin/users
echo "=== 3. create user (expect 201) ==="; req POST /api/admin/users '{"username":"newstudent","password":"NewPass123","fullName":"New Student","roles":["STUDENT"]}'
echo "=== 4. duplicate username (expect 409) ==="; req POST /api/admin/users '{"username":"newstudent","password":"NewPass123","fullName":"Dup","roles":["STUDENT"]}'
echo "=== 5. short password (expect 400) ==="; req POST /api/admin/users '{"username":"x","password":"short","fullName":"X","roles":["STUDENT"]}'
echo "=== 6. update user 5 (expect 200) ==="; req PUT /api/admin/users/5 '{"fullName":"Updated Student","enabled":true,"roles":["STUDENT","CLASS_REPRESENTATIVE"]}'
echo "=== 7. reset password user 5 (expect 204) ==="; req POST /api/admin/users/5/reset-password '{"newPassword":"ResetPass123"}'
echo "=== 8. login user 5 with new password (expect 200) ==="; do_login newstudent "ResetPass123"
echo "=== 9. disable user 5 (expect 200) ==="; req PUT /api/admin/users/5 '{"fullName":"Updated Student","enabled":false,"roles":["STUDENT"]}'
echo "=== 10. login disabled user 5 (expect 401) ==="; do_login newstudent "ResetPass123"
echo "=== 11. delete user 5 (expect 204) ==="; req DELETE /api/admin/users/5
echo "=== 12. self-delete admin (expect 400) ==="; req DELETE /api/admin/users/1
