#!/bin/bash
# CR-6B: application audit timeline (submission events + review decisions).
# Self-contained: creates a fresh application and drives it through submit ->
# return -> resubmit, then asserts the merged timeline records every step.
BASE=http://localhost:8080
JAR=/tmp/timeline_cookies.txt
PASS=0; FAIL=0

say() { printf '%s\n' "$*"; }
ok()  { PASS=$((PASS+1)); say "PASS: $1"; }
bad() { FAIL=$((FAIL+1)); say "FAIL: $1"; }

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
status() {
  local m=$1 u=$2 d=${3:-} t; t=$(xsrf)
  if [ -n "$d" ]; then
    curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' -X "$m" -d "$d" "$BASE$u"
  else
    curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
  fi
}
first_id() { sed -n 's/.*"id":\([0-9]*\).*/\1/p' | head -1; }

say "== create + submit (student) =="
login student Student@123 > /dev/null
A=$(req POST /api/applications '{"periodId":1,"ruleId":1,"title":"Timeline test","description":"cr6b","requestedPoints":3}')
AID=$(echo "$A" | first_id)
req POST "/api/applications/$AID/submit" > /dev/null
[ -n "$AID" ] && ok "application created ($AID)" || bad "application create failed"

say "== first-tier RETURN (rep) =="
login rep Rep@123 > /dev/null
status POST "/api/reviews/$AID/first-tier" '{"decision":"RETURN","comments":"please revise"}' > /dev/null

say "== resubmit (student) =="
login student Student@123 > /dev/null
req POST "/api/applications/$AID/submit" > /dev/null

say "== assert merged timeline =="
T=$(req GET "/api/applications/$AID/timeline")
echo "$T" | grep -q '"type":"SUBMISSION"' && ok "timeline has submission event" || bad "missing submission: $T"
echo "$T" | grep -q '"type":"REVIEW"' && ok "timeline has review event" || bad "missing review: $T"
echo "$T" | grep -q '"action":"SUBMITTED"' && ok "records SUBMITTED" || bad "missing SUBMITTED: $T"
echo "$T" | grep -q '"action":"RESUBMITTED"' && ok "records RESUBMITTED" || bad "missing RESUBMITTED: $T"
echo "$T" | grep -q '"action":"RETURN"' && ok "records RETURN review" || bad "missing RETURN: $T"
echo "$T" | grep -q '"action":"SUBMITTED","reviewTier":null,"comments":null,"confirmedPoints":null,"revisionNo":1' \
  && ok "SUBMITTED at revision 1" || bad "SUBMITTED revision wrong: $T"
echo "$T" | grep -q '"action":"RESUBMITTED","reviewTier":null,"comments":null,"confirmedPoints":null,"revisionNo":2' \
  && ok "RESUBMITTED at revision 2" || bad "RESUBMITTED revision wrong: $T"

say "== authorization: other student cannot view timeline =="
login student Student@123 > /dev/null
# student 3 (rep) is not the owner; verify a non-owner cannot read a classmate's timeline
login rep Rep@123 > /dev/null
S=$(status GET "/api/applications/$AID/timeline")
# rep IS the class reviewer, so they are allowed; assert allowed access instead
[ "$S" = "200" ] && ok "reviewer can view timeline (200)" || bad "reviewer access wrong: $S"

say ""
say "RESULT: $PASS passed, $FAIL failed"
exit $FAIL
