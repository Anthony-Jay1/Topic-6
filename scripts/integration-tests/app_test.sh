#!/usr/bin/env bash
set -u
BASE=http://127.0.0.1:8080

curl -s --retry 40 --retry-delay 1 --retry-connrefused -o /dev/null -w "health: %{http_code}\n" "$BASE/actuator/health"

login() {
  local role="$1" u="$2" p="$3"
  local cj="/tmp/cj_$role.txt"
  rm -f "$cj"
  curl -s -c "$cj" "$BASE/api/auth/csrf" > /dev/null
  local x
  x=$(awk '$6=="XSRF-TOKEN"{print $7}' "$cj" | head -1)
  curl -s -b "$cj" -c "$cj" -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $x" \
    -d "{\"username\":\"$u\",\"password\":\"$p\"}" "$BASE/api/auth/login" > /dev/null
}

req() {
  local role="$1" method="$2" path="$3" body="${4:-}"
  local cj="/tmp/cj_$role.txt"
  local x
  x=$(awk '$6=="XSRF-TOKEN"{print $7}' "$cj" | head -1)
  local args=(-s -b "$cj" -c "$cj" -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $x" -X "$method")
  if [ -n "$body" ]; then args+=(-d "$body"); fi
  curl "${args[@]}" "$BASE$path" -w " [%{http_code}]\n"
}

# ---- setup as admin ----
login admin admin "Admin@123"
echo "=== setup profiles + assignments ==="
req admin POST /api/admin/students '{"userId":3,"studentNumber":"S2001","classId":1}'
req admin POST /api/admin/students '{"userId":4,"studentNumber":"S2002","classId":1}'
req admin POST /api/admin/representatives '{"userId":3,"classId":1}'
req admin POST /api/admin/advisors '{"advisorId":2,"classId":1}'

# ---- student lifecycle ----
login student student "Student@123"
echo "=== 1. create application (draft, expect 201) ==="
req student POST /api/applications '{"periodId":1,"ruleId":1,"title":"Academic Excellence","description":"Won the scholarship","requestedPoints":10}'
echo "=== 2. list mine ==="
req student GET /api/applications/mine
echo "=== 3. update application 1 (expect 200) ==="
req student PUT /api/applications/1 '{"ruleId":1,"title":"Academic Excellence (updated)","description":"Won the scholarship","requestedPoints":10}'
echo "=== 4. submit application 1 (expect PENDING_FIRST_REVIEW) ==="
req student POST /api/applications/1/submit
echo "=== 5. submit again (expect 400) ==="
req student POST /api/applications/1/submit
echo "=== 6. create then delete a draft ==="
req student POST /api/applications '{"periodId":1,"ruleId":3,"title":"Civic Conduct","description":"Volunteered","requestedPoints":5}'
req student DELETE /api/applications/2
echo "=== 7. student list (expect 1 remaining) ==="
req student GET /api/applications/mine

# ---- cross-student access ----
login rep rep "Rep@123"
echo "=== 8. rep reads student's application 1 (expect 404) ==="
req rep GET /api/applications/1

# ---- delete guard ----
login admin admin "Admin@123"
echo "=== 9. delete student 4 profile with application (expect 400) ==="
req admin DELETE /api/admin/students/4
