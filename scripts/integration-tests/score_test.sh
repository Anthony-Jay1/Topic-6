#!/bin/bash
# Base score + deduction test suite
BASE=http://localhost:8080
JAR=/tmp/score_cookies.txt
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
jreq() {
  local m=$1 u=$2 d=${3:-} t; t=$(xsrf)
  if [ -n "$d" ]; then
    curl -s -b "$JAR" -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' -X "$m" -d "$d" "$BASE$u"
  else
    curl -s -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
  fi
}
jst() {
  local m=$1 u=$2 d=${3:-} t; t=$(xsrf)
  if [ -n "$d" ]; then
    curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' -X "$m" -d "$d" "$BASE$u"
  else
    curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
  fi
}
first_id() { sed -n 's/.*"id":\([0-9]*\).*/\1/p' | head -1; }

say "== login =="
check "advisor login 200" "$(login advisor Advisor@123)" "200"

say "== base scores =="
S=$(jst POST /api/scores '{"studentId":4,"periodId":1,"score":85.5}')
check "create base score 201" "$S" "201"
B=$(jreq POST /api/scores '{"studentId":4,"periodId":1,"score":90}')
echo "$B" | grep -q '"score":90' && ok "upsert updates score to 90" || bad "upsert failed: $B"
LIST=$(jreq GET '/api/scores?periodId=1')
echo "$LIST" | grep -q '"studentId":4' && ok "advisor list includes student 4" || bad "list missing student 4: $LIST"

S=$(jst POST /api/scores '{"studentId":4,"periodId":1,"score":101}')
check "score > 100 rejected (400)" "$S" "400"
S=$(jst POST /api/scores '{"studentId":4,"periodId":1,"score":-1}')
check "score < 0 rejected (400)" "$S" "400"

say "-- student reads own score --"
check "student login 200" "$(login student Student@123)" "200"
MINE=$(jreq GET /api/scores/mine)
echo "$MINE" | grep -q '"score":90' && ok "student sees own score 90" || bad "mine missing score: $MINE"
S=$(jst POST /api/scores '{"studentId":4,"periodId":1,"score":50}')
check "student cannot enter scores (403)" "$S" "403"

say "== deductions =="
check "advisor login 200" "$(login advisor Advisor@123)" "200"
S=$(jst POST /api/deductions '{"studentId":4,"periodId":1,"categoryId":6,"reason":"Late to class twice","points":2}')
check "create deduction 201" "$S" "201"
D=$(jreq POST /api/deductions '{"studentId":4,"periodId":1,"categoryId":6,"reason":"Late to class twice","points":2}')
DID=$(echo "$D" | first_id)
echo "$D" | grep -q '"status":"PENDING_CONFIRMATION"' && ok "deduction starts PENDING_CONFIRMATION" || bad "wrong initial status: $D"
echo "$D" | grep -q '"categoryId":6' && ok "deduction category linked" || bad "category missing"

say "-- invalid decision --"
S=$(jst POST "/api/deductions/$DID/decision" '{"decision":"MAYBE"}')
check "invalid decision rejected (400)" "$S" "400"

say "-- confirm deduction --"
R=$(jreq POST "/api/deductions/$DID/decision" '{"decision":"CONFIRM"}')
echo "$R" | grep -q '"status":"CONFIRMED"' && ok "deduction CONFIRMED" || bad "confirm failed: $R"
echo "$R" | grep -q '"confirmedBy":2' && ok "confirmed_by recorded" || bad "confirmed_by missing: $R"
S=$(jst POST "/api/deductions/$DID/decision" '{"decision":"REJECT"}')
check "double-decision rejected (400)" "$S" "400"

say "-- student reads own deductions --"
check "student login 200" "$(login student Student@123)" "200"
DM=$(jreq GET /api/deductions/mine)
echo "$DM" | grep -q '"status":"CONFIRMED"' && ok "student sees confirmed deduction" || bad "mine missing deduction: $DM"
S=$(jst POST /api/deductions '{"studentId":4,"periodId":1,"categoryId":6,"reason":"x","points":1}')
check "student cannot create deduction (403)" "$S" "403"

say ""
say "RESULT: $PASS passed, $FAIL failed"
exit $FAIL
