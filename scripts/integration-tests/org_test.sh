#!/usr/bin/env bash
set -u
BASE=http://127.0.0.1:8080

echo "=== wait for backend ==="
curl -s --retry 40 --retry-delay 1 --retry-connrefused -o /dev/null -w "health: %{http_code}\n" "$BASE/actuator/health"

# login as admin
rm -f /tmp/cj_admin.txt
curl -s -c /tmp/cj_admin.txt "$BASE/api/auth/csrf" > /dev/null
XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' /tmp/cj_admin.txt | head -1)
curl -s -b /tmp/cj_admin.txt -c /tmp/cj_admin.txt -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $XSRF" \
  -d '{"username":"admin","password":"Admin@123"}' "$BASE/api/auth/login" > /dev/null

admin_req() {
  local method="$1" path="$2" body="${3:-}"
  local args=(-s -b /tmp/cj_admin.txt -c /tmp/cj_admin.txt -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $XSRF" -X "$method")
  if [ -n "$body" ]; then args+=(-d "$body"); fi
  curl "${args[@]}" "$BASE$path" -w " [%{http_code}]\n"
}

echo "=== 1. list majors (expect 2 seeded) ==="; admin_req GET /api/admin/majors
echo "=== 2. create major (expect 201) ==="; admin_req POST /api/admin/majors '{"code":"AI","name":"Artificial Intelligence"}'
echo "=== 3. list classes (expect 4 seeded) ==="; admin_req GET /api/admin/classes
echo "=== 4. create class under major 3 (expect 201) ==="; admin_req POST /api/admin/classes '{"majorId":3,"code":"AI2401","name":"AI Class 2401"}'
echo "=== 5. validation: blank code (expect 400) ==="; admin_req POST /api/admin/majors '{"code":"","name":"Bad"}'
echo "=== 6. update major 3 (expect 200) ==="; admin_req PUT /api/admin/majors/3 '{"code":"AI","name":"Artificial Intelligence & ML"}'
echo "=== 7. delete empty class 5 (expect 204) ==="; admin_req DELETE /api/admin/classes/5
echo "=== 8. delete major 1 with classes (expect 400) ==="; admin_req DELETE /api/admin/majors/1

echo "=== 9. student hits admin endpoint (expect 403) ==="
rm -f /tmp/cj_stu.txt
curl -s -c /tmp/cj_stu.txt "$BASE/api/auth/csrf" > /dev/null
XS=$(awk '$6=="XSRF-TOKEN"{print $7}' /tmp/cj_stu.txt | head -1)
curl -s -b /tmp/cj_stu.txt -c /tmp/cj_stu.txt -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $XS" \
  -d '{"username":"student","password":"Student@123"}' "$BASE/api/auth/login" > /dev/null
curl -s -b /tmp/cj_stu.txt "$BASE/api/admin/majors" -w " [%{http_code}]\n"

echo "=== 10. cleanup: delete major 3 (expect 204) ==="; admin_req DELETE /api/admin/majors/3
