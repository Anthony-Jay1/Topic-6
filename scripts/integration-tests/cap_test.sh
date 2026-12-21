#!/bin/bash
# CR-6A: per-category bonus point cap (single-category cap enforcement).
# Run AFTER score_test.sh, app_test.sh, review_test.sh and ranking_test.sh, which
# seed the base score, deductions and 15 academic bonus points for student 4.
BASE=http://localhost:8080
JAR=/tmp/cap_cookies.txt
PASS=0; FAIL=0

say() { printf '%s\n' "$*"; }
ok()  { PASS=$((PASS+1)); say "PASS: $1"; }
bad() { FAIL=$((FAIL+1)); say "FAIL: $1"; }

xsrf() { grep 'XSRF-TOKEN' "$JAR" | awk '{print $7}'; }
login() { # user pass -> http status
  rm -f "$JAR"
  curl -s -c "$JAR" "$BASE/api/auth/csrf" > /dev/null
  local t; t=$(xsrf)
  curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -c "$JAR" \
    -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" "$BASE/api/auth/login"
}
req() { # method url [data]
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

say "== CR-6A: configure a category cap (admin) =="
check_admin() { :; }
login admin Admin@123 > /dev/null
# CULTURAL_SPORTS is category id 3. Cap it at 6 so a 8-point total is capped.
R=$(req PUT /api/admin/categories/3 '{"code":"CULTURAL_SPORTS","name":"Cultural and Sports Activities","description":"Participation and awards in cultural and sporting events.","active":true,"maxScore":6}')
echo "$R" | grep -q '"maxScore":6' && ok "admin sets category cap to 6" || bad "cap not set: $R"
R2=$(req GET /api/admin/categories)
echo "$R2" | grep -q '"maxScore":6' && ok "cap persists on read-back" || bad "cap missing on read-back: $R2"

say "== create two CULTURAL_SPORTS applications (student) =="
login student Student@123 > /dev/null
A=$(req POST /api/applications '{"periodId":1,"ruleId":4,"title":"Cultural Activity","description":"cap test","requestedPoints":4}')
AID=$(echo "$A" | first_id)
req POST "/api/applications/$AID/submit" > /dev/null
B=$(req POST /api/applications '{"periodId":1,"ruleId":5,"title":"Sports Award","description":"cap test","requestedPoints":4}')
BID=$(echo "$B" | first_id)
req POST "/api/applications/$BID/submit" > /dev/null
[ -n "$AID" ] && [ -n "$BID" ] && ok "two apps created" || bad "apps not created: $A $B"

say "== approve through both tiers (rep then advisor) =="
login rep Rep@123 > /dev/null
status POST "/api/reviews/$AID/first-tier" '{"decision":"APPROVE","comments":"ok"}' > /dev/null
status POST "/api/reviews/$BID/first-tier" '{"decision":"APPROVE","comments":"ok"}' > /dev/null
login advisor Advisor@123 > /dev/null
status POST "/api/reviews/$AID/second-tier" '{"decision":"CONFIRM","confirmedPoints":4}' > /dev/null
status POST "/api/reviews/$BID/second-tier" '{"decision":"CONFIRM","confirmedPoints":4}' > /dev/null

say "== verify cap applied: raw 8 capped to 6 (student) =="
login student Student@123 > /dev/null
M=$(req GET '/api/ranking/mine?periodId=1')
# Existing academic bonus is 15 (uncapped). New cultural/sports raw is 8, capped to 6.
echo "$M" | grep -q '"rawBonusPoints":23.00' && ok "raw bonus 23.00 (15 + 8)" || bad "raw bonus wrong: $M"
echo "$M" | grep -q '"bonusPoints":21.00' && ok "capped bonus 21.00 (15 + 6)" || bad "capped bonus wrong: $M"
# Total = base 90 + capped 21 - deduction 2 = 109.
echo "$M" | grep -q '"total":109.00' && ok "total 109.00 (90 + 21 - 2)" || bad "total wrong: $M"

say "== NULL cap = uncapped (admin) =="
login admin Admin@123 > /dev/null
R=$(req PUT /api/admin/categories/3 '{"code":"CULTURAL_SPORTS","name":"Cultural and Sports Activities","description":"Participation and awards in cultural and sporting events.","active":true,"maxScore":null}')
echo "$R" | grep -q '"maxScore":null' && ok "admin clears cap (null)" || bad "cap not cleared: $R"
login student Student@123 > /dev/null
M2=$(req GET '/api/ranking/mine?periodId=1')
echo "$M2" | grep -q '"bonusPoints":23.00' && ok "uncapped after clearing: bonus 23.00" || bad "uncapped bonus wrong: $M2"

say ""
say "RESULT: $PASS passed, $FAIL failed"
exit $FAIL
