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

echo "=== 1. list categories (expect 6) ==="; req GET /api/admin/categories
echo "=== 2. list rules (expect 9) ==="; req GET /api/admin/rules
echo "=== 3. create category (expect 201) ==="; req POST /api/admin/categories '{"code":"RESEARCH","name":"Research","description":"Research output","active":true}'
echo "=== 4. create rule under category 7 (expect 201) ==="; req POST /api/admin/rules '{"categoryId":7,"name":"Research Paper","defaultPoints":10,"active":true}'
echo "=== 5. update rule 10 (expect 200) ==="; req PUT /api/admin/rules/10 '{"categoryId":7,"name":"Research Paper (SCI)","defaultPoints":15,"active":true}'
echo "=== 6. negative points (expect 400) ==="; req POST /api/admin/rules '{"categoryId":7,"name":"Bad","defaultPoints":-1,"active":true}'
echo "=== 7. delete rule 10 (expect 204) ==="; req DELETE /api/admin/rules/10
echo "=== 8. delete empty category 7 (expect 204) ==="; req DELETE /api/admin/categories/7
echo "=== 9. delete category 1 with rules (expect 400) ==="; req DELETE /api/admin/categories/1

# student read endpoints
rm -f /tmp/cj_stu.txt
curl -s -c /tmp/cj_stu.txt "$BASE/api/auth/csrf" > /dev/null
XS=$(awk '$6=="XSRF-TOKEN"{print $7}' /tmp/cj_stu.txt | head -1)
curl -s -b /tmp/cj_stu.txt -c /tmp/cj_stu.txt -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $XS" \
  -d '{"username":"student","password":"Student@123"}' "$BASE/api/auth/login" > /dev/null
echo "=== 10. student: active categories ==="; curl -s -b /tmp/cj_stu.txt "$BASE/api/categories" -w " [%{http_code}]\n"
echo "=== 11. student: active rules for category 1 ==="; curl -s -b /tmp/cj_stu.txt "$BASE/api/categories/1/rules" -w " [%{http_code}]\n"
