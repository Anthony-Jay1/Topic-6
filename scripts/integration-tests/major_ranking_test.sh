#!/bin/bash
# Major-level ranking: admin sees any major, advisor only their own majors,
# students are blocked. Uses the seeded majors: 1 = Software Engineering, 2 = CS.
BASE=http://localhost:8080
JAR=/tmp/major_cookies.txt
PASS=0; FAIL=0

say() { printf '%s\n' "$*"; }
ok()  { PASS=$((PASS+1)); say "PASS: $1"; }
bad() { FAIL=$((FAIL+1)); say "FAIL: $1"; }
check() { if [ "$2" = "$3" ]; then ok "$1"; else bad "$1 (expected $2, got $3)"; fi }

xsrf() { grep 'XSRF-TOKEN' "$JAR" | awk '{print $7}'; }
login() {
  rm -f "$JAR"
  curl -s -c "$JAR" "$BASE/api/auth/csrf" > /dev/null
  local t; t=$(xsrf)
  curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -c "$JAR" \
    -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" "$BASE/api/auth/login"
}
req() {
  local m=$1 u=$2 d=${3:-} t; t=$(xsrf)
  if [ -n "$d" ]; then
    curl -s -b "$JAR" -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' -X "$m" -d "$d" "$BASE$u"
  else
    curl -s -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
  fi
}
st() {
  local u=$1 t; t=$(xsrf)
  curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" "$BASE$u"
}

say "== admin sees any major =="
login admin Admin@123 > /dev/null
R=$(req GET '/api/ranking/major?majorId=1&periodId=1')
echo "$R" | grep -q '"studentId":4' && ok "major 1 (SE) includes student 4" || bad "major 1 missing student 4: $R"
echo "$R" | grep -q '"studentId":3' && ok "major 1 (SE) includes student 3" || bad "major 1 missing student 3: $R"

say "== advisor sees their own major =="
login advisor Advisor@123 > /dev/null
R=$(req GET '/api/ranking/major?majorId=1&periodId=1')
echo "$R" | grep -q '"studentId":4' && ok "advisor sees major 1 (SE)" || bad "advisor major 1 failed: $R"

say "== advisor blocked from a major they do not advise =="
S=$(st GET '/api/ranking/major?majorId=2&periodId=1')
check "advisor major 2 (CS) -> 403" "$S" "403"

say "== student blocked from major ranking =="
login student Student@123 > /dev/null
S=$(st GET '/api/ranking/major?majorId=1&periodId=1')
check "student major ranking -> 403" "$S" "403"

say ""
say "RESULT: $PASS passed, $FAIL failed"
exit $FAIL
