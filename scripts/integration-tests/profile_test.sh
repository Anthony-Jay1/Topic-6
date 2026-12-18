#!/usr/bin/env bash
set -u
BASE=http://127.0.0.1:8080

curl -s --retry 40 --retry-delay 1 --retry-connrefused -o /dev/null -w "health: %{http_code}\n" "$BASE/actuator/health"

# admin login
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

my_classes() {
  local u="$1" p="$2"
  rm -f /tmp/cj_mc.txt
  curl -s -c /tmp/cj_mc.txt "$BASE/api/auth/csrf" > /dev/null
  local x
  x=$(awk '$6=="XSRF-TOKEN"{print $7}' /tmp/cj_mc.txt | head -1)
  curl -s -b /tmp/cj_mc.txt -c /tmp/cj_mc.txt -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $x" \
    -d "{\"username\":\"$u\",\"password\":\"$p\"}" "$BASE/api/auth/login" > /dev/null
  curl -s -b /tmp/cj_mc.txt "$BASE/api/org/my-classes" -w " [%{http_code}]\n"
}

echo "=== 1. list students (empty) ==="; req GET /api/admin/students
echo "=== 2. create profile for user 4 (expect 201) ==="; req POST /api/admin/students '{"userId":4,"studentNumber":"S1001","classId":1}'
echo "=== 3. create profile for user 3 (expect 201) ==="; req POST /api/admin/students '{"userId":3,"studentNumber":"S1002","classId":1}'
echo "=== 4. profile for advisor (no STUDENT role, expect 400) ==="; req POST /api/admin/students '{"userId":2,"studentNumber":"S9999","classId":1}'
echo "=== 5. duplicate student number via update (expect 409) ==="; req PUT /api/admin/students/4 '{"userId":4,"studentNumber":"S1002","classId":1}'
echo "=== 6. assign rep user 3 -> class 1 (expect 201) ==="; req POST /api/admin/representatives '{"userId":3,"classId":1}'
echo "=== 7. assign rep user 4 (no rep role, expect 400) ==="; req POST /api/admin/representatives '{"userId":4,"classId":2}'
echo "=== 8. assign advisor user 2 -> class 1 (expect 201) ==="; req POST /api/admin/advisors '{"advisorId":2,"classId":1}'
echo "=== 9. assign advisor user 2 -> class 2 (expect 201) ==="; req POST /api/admin/advisors '{"advisorId":2,"classId":2}'
echo "=== 10. assign advisor user 3 (no advisor role, expect 400) ==="; req POST /api/admin/advisors '{"advisorId":3,"classId":3}'

echo "=== 11. my-classes: advisor (expect classes 1 and 2) ==="; my_classes advisor "Advisor@123"
echo "=== 12. my-classes: rep (expect class 1) ==="; my_classes rep "Rep@123"
echo "=== 13. my-classes: student (expect class 1) ==="; my_classes student "Student@123"

echo "=== 14. cleanup ==="
req DELETE /api/admin/representatives/3
req DELETE /api/admin/advisors/2/1
req DELETE /api/admin/advisors/2/2
req DELETE /api/admin/students/3
req DELETE /api/admin/students/4
echo "=== 15. list students after cleanup (expect empty) ==="; req GET /api/admin/students
