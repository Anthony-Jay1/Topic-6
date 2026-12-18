#!/bin/bash
# Statistics + Excel export test suite
BASE=http://localhost:8080
JAR=/tmp/report_cookies.txt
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
  local m=$1 u=$2 t; t=$(xsrf)
  curl -s -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
}
st() {
  local m=$1 u=$2 t; t=$(xsrf)
  curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
}

say "== statistics =="
check "advisor login 200" "$(login advisor Advisor@123)" "200"
S=$(req GET '/api/statistics?periodId=1')
say "stats: $S"
echo "$S" | grep -q '"periodId":1' && ok "period id" || bad "period id missing"
echo "$S" | grep -q '"studentCount":2' && ok "student count 2" || bad "student count wrong"
echo "$S" | grep -q '"averageTotal":51.50' && ok "average 51.50" || bad "average wrong"
echo "$S" | grep -q '"highestTotal":103.00' && ok "highest 103.00" || bad "highest wrong"
echo "$S" | grep -q '"lowestTotal":0.00' && ok "lowest 0.00" || bad "lowest wrong"
echo "$S" | grep -q '"totalBonusPoints":15.00' && ok "total bonus 15.00" || bad "total bonus wrong"
echo "$S" | grep -q '"totalDeductionPoints":2.00' && ok "total deduction 2.00" || bad "total deduction wrong"
echo "$S" | grep -q '"byClass":\[{"classId":1' && ok "per-class breakdown" || bad "byClass missing"

say "== excel export =="
curl -s -D /tmp/exp_headers.txt -o /tmp/scores.xlsx -b "$JAR" -H "X-XSRF-TOKEN: $(xsrf)" "$BASE/api/export/scores?periodId=1"
MAGIC=$(head -c 2 /tmp/scores.xlsx)
check "xlsx magic bytes (PK)" "$MAGIC" "PK"
grep -qi 'spreadsheetml' /tmp/exp_headers.txt && ok "xlsx content-type" || bad "wrong content type"
grep -qi 'Content-Disposition' /tmp/exp_headers.txt && ok "attachment disposition" || bad "missing content-disposition"
SIZE=$(stat -f%z /tmp/scores.xlsx 2>/dev/null || stat -c%s /tmp/scores.xlsx)
check "non-empty file" "$( [ "$SIZE" -gt 500 ] && echo ok )" "ok"

say "== student blocked =="
check "student login 200" "$(login student Student@123)" "200"
check "student statistics 403" "$(st GET '/api/statistics?periodId=1')" "403"
check "student export 403" "$(st GET '/api/export/scores?periodId=1')" "403"

say ""
say "RESULT: $PASS passed, $FAIL failed"
exit $FAIL
