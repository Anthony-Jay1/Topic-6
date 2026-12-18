#!/bin/bash
# Score calculation + ranking test suite
BASE=http://localhost:8080
JAR=/tmp/ranking_cookies.txt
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
  local m=$1 u=$2 t; t=$(xsrf)
  curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
}

say "== advisor ranking =="
check "advisor login 200" "$(login advisor Advisor@123)" "200"
R=$(req GET '/api/ranking?periodId=1')
say "ranking response: $R"
echo "$R" | grep -q '"studentId":4' && ok "student 4 present" || bad "student 4 missing"
echo "$R" | grep -q '"studentId":3' && ok "student 3 present" || bad "student 3 missing"
echo "$R" | grep -q '"total":103.00' && ok "student 4 total 103.00 (90+15-2)" || bad "total 103.00 missing"
echo "$R" | grep -q '"rank":1' && ok "rank 1 assigned" || bad "rank 1 missing"
echo "$R" | grep -q '"rank":2' && ok "rank 2 assigned" || bad "rank 2 missing"

say "== student own total =="
check "student login 200" "$(login student Student@123)" "200"
M=$(req GET '/api/ranking/mine?periodId=1')
say "mine response: $M"
echo "$M" | grep -q '"baseScore":90.00' && ok "base 90.00" || bad "base 90.00 missing"
echo "$M" | grep -q '"bonusPoints":15.00' && ok "bonus 15.00" || bad "bonus 15.00 missing"
echo "$M" | grep -q '"deductionPoints":2.00' && ok "deduction 2.00" || bad "deduction 2.00 missing"
echo "$M" | grep -q '"total":103.00' && ok "total 103.00" || bad "total 103.00 missing"

say "== student cannot view full ranking =="
S=$(st GET '/api/ranking?periodId=1')
check "student ranking access 403" "$S" "403"

say ""
say "RESULT: $PASS passed, $FAIL failed"
exit $FAIL
