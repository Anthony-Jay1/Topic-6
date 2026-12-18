#!/bin/bash
# Two-tier review workflow test suite
BASE=http://localhost:8080
JAR=/tmp/review_cookies.txt
PASS=0; FAIL=0

say() { printf '%s\n' "$*"; }
ok()   { PASS=$((PASS+1)); say "PASS: $1"; }
bad()  { FAIL=$((FAIL+1)); say "FAIL: $1"; }
check() { # description expected actual
  if [ "$2" = "$3" ]; then ok "$1"; else bad "$1 (expected $2, got $3)"; fi
}

xsrf() { grep 'XSRF-TOKEN' "$JAR" | awk '{print $7}'; }

login() { # user pass -> http status of login
  rm -f "$JAR"
  curl -s -c "$JAR" "$BASE/api/auth/csrf" > /dev/null
  local t; t=$(xsrf)
  curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -c "$JAR" \
    -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" "$BASE/api/auth/login"
}

req() { # method url [data] -> prints body then status
  local m=$1 u=$2 d=${3:-} t; t=$(xsrf)
  if [ -n "$d" ]; then
    curl -s -b "$JAR" -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' -X "$m" -d "$d" "$BASE$u"
  else
    curl -s -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
  fi
}
status() { # method url [data] -> status only
  local m=$1 u=$2 d=${3:-} t; t=$(xsrf)
  if [ -n "$d" ]; then
    curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' -X "$m" -d "$d" "$BASE$u"
  else
    curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
  fi
}
first_id() { sed -n 's/.*"id":\([0-9]*\).*/\1/p' | head -1; }

say "== login sanity =="
check "rep login 200" "$(login rep Rep@123)" "200"
check "advisor login 200" "$(login advisor Advisor@123)" "200"
check "student login 200" "$(login student Student@123)" "200"

# ---------- first tier ----------
say "== first tier (rep) =="
login rep Rep@123 > /dev/null
Q=$(req GET /api/reviews/first-tier)
echo "$Q" | grep -q '"id":1' && ok "first-tier queue lists app 1" || bad "first-tier queue missing app 1"

say "-- rep self-review: rep creates + submits own app --"
NEW=$(req POST /api/applications '{"periodId":1,"ruleId":1,"title":"Rep own award","description":"self test","requestedPoints":3}')
REPID=$(echo "$NEW" | first_id)
check "rep created own app (id=$REPID)" "$( [ -n "$REPID" ] && echo ok )" "ok"
req POST "/api/applications/$REPID/submit" > /dev/null
Q2=$(req GET /api/reviews/first-tier)
echo "$Q2" | grep -q "\"id\":$REPID" && bad "self-review prevention failed (own app in queue)" || ok "own app excluded from first-tier queue"
echo "$Q2" | grep -q '"id":1' && ok "app 1 still in queue" || bad "app 1 missing after self app"

say "-- rep approves app 1 -> PENDING_SECOND_REVIEW --"
S=$(status POST /api/reviews/1/first-tier '{"decision":"APPROVE","comments":"Looks good"}')
check "approve returns 201" "$S" "201"
S=$(status POST /api/reviews/1/first-tier '{"decision":"APPROVE","comments":"again"}')
check "duplicate first-tier review rejected (400)" "$S" "400"

say "-- self-review guard: rep reviews own submitted app --"
S=$(status POST "/api/reviews/$REPID/first-tier" '{"decision":"APPROVE"}')
check "self-review blocked (400)" "$S" "400"

say "-- invalid decision --"
# create another student app to test invalid decision path
login student Student@123 > /dev/null
NEW3=$(req POST /api/applications '{"periodId":1,"ruleId":1,"title":"Second award","description":"batch prep","requestedPoints":5}')
A3=$(echo "$NEW3" | first_id)
req POST "/api/applications/$A3/submit" > /dev/null
login rep Rep@123 > /dev/null
S=$(status POST "/api/reviews/$A3/first-tier" '{"decision":"BANANA"}')
check "invalid decision rejected (400)" "$S" "400"
S=$(status POST "/api/reviews/$A3/first-tier" '{"decision":"APPROVE"}')
check "approve second app 201" "$S" "201"

# ---------- second tier ----------
say "== second tier (advisor) =="
login advisor Advisor@123 > /dev/null
Q=$(req GET /api/reviews/second-tier)
echo "$Q" | grep -q '"id":1' && ok "second-tier queue lists app 1" || bad "second-tier queue missing app 1"
echo "$Q" | grep -q "\"id\":$A3" && ok "second-tier queue lists app $A3" || bad "second-tier queue missing app $A3"

say "-- confirm app 1 without points -> 400 --"
S=$(status POST /api/reviews/1/second-tier '{"decision":"CONFIRM","comments":"approved"}')
check "confirm without points rejected (400)" "$S" "400"

say "-- batch confirm both apps --"
BODY="{\"items\":[{\"applicationId\":1,\"decision\":\"CONFIRM\",\"comments\":\"batch ok\",\"confirmedPoints\":10},{\"applicationId\":$A3,\"decision\":\"CONFIRM\",\"comments\":\"batch ok\",\"confirmedPoints\":5}]}"
S=$(status POST /api/reviews/second-tier/batch "$BODY")
check "batch confirm returns 201" "$S" "201"

say "-- confirm already-approved app 1 again -> 400 --"
S=$(status POST /api/reviews/1/second-tier '{"decision":"CONFIRM","confirmedPoints":9}')
check "re-confirm approved app rejected (400)" "$S" "400"

say "-- unauthorized: student tries advisor review --"
login student Student@123 > /dev/null
S=$(status POST /api/reviews/1/second-tier '{"decision":"CONFIRM","confirmedPoints":9}')
check "student not advisor blocked (400/403)" "$( [ "$S" = "400" ] || [ "$S" = "403" ] && echo ok )" "ok"

say "-- unauthorized: student tries first-tier review --"
S=$(status POST /api/reviews/1/first-tier '{"decision":"APPROVE"}')
check "student not rep blocked (400/403)" "$( [ "$S" = "400" ] || [ "$S" = "403" ] && echo ok )" "ok"

# ---------- history ----------
say "== review history =="
login advisor Advisor@123 > /dev/null
H=$(req GET /api/applications/1/reviews)
echo "$H" | grep -q '"reviewTier":1' && ok "history has tier-1 record" || bad "history missing tier-1"
echo "$H" | grep -q '"reviewTier":2' && ok "history has tier-2 record" || bad "history missing tier-2"
echo "$H" | grep -q '"decision":"APPROVE"' && ok "history records APPROVE" || bad "history missing APPROVE decision"
echo "$H" | grep -q '"decision":"CONFIRM"' && ok "history records CONFIRM" || bad "history missing CONFIRM decision"

login student Student@123 > /dev/null
S=$(status GET /api/applications/1/reviews)
check "student (owner) can view history 200" "$S" "200"

say ""
say "RESULT: $PASS passed, $FAIL failed"
exit $FAIL
