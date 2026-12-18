#!/bin/bash
# Attachment upload/download test suite
BASE=http://localhost:8080
JAR=/tmp/att_cookies.txt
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
jreq() { # method url [data] -> body
  local m=$1 u=$2 d=${3:-} t; t=$(xsrf)
  if [ -n "$d" ]; then
    curl -s -b "$JAR" -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' -X "$m" -d "$d" "$BASE$u"
  else
    curl -s -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
  fi
}
jst() { # method url [data] -> status
  local m=$1 u=$2 d=${3:-} t; t=$(xsrf)
  if [ -n "$d" ]; then
    curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -H 'Content-Type: application/json' -X "$m" -d "$d" "$BASE$u"
  else
    curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $t" -X "$m" "$BASE$u"
  fi
}
first_id() { sed -n 's/.*"id":\([0-9]*\).*/\1/p' | head -1; }

# fixtures
printf 'fake pdf evidence body\n' > /tmp/evidence.pdf
printf 'plain text, should be rejected\n' > /tmp/note.txt

say "== login =="
check "student login 200" "$(login student Student@123)" "200"

say "== create fresh draft application =="
BODY='{"periodId":1,"ruleId":1,"title":"Evidence app","description":"for attachment test","requestedPoints":4}'
NEW=$(jreq POST /api/applications "$BODY")
APP=$(echo "$NEW" | first_id)
say "created application id=$APP"

say "== upload a valid PDF =="
T=$(xsrf)
UP=$(curl -s -w '\n%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $T" \
  -F 'file=@/tmp/evidence.pdf;type=application/pdf' "$BASE/api/applications/$APP/attachments")
STATUS=$(echo "$UP" | tail -1)
BODY=$(echo "$UP" | sed '$d')
check "upload returns 201" "$STATUS" "201"
echo "$BODY" | grep -q '"originalFilename":"evidence.pdf"' && ok "original filename preserved" || bad "original filename wrong: $BODY"
echo "$BODY" | grep -q '"contentType":"application/pdf"' && ok "content type stored" || bad "content type wrong"
SP=$(echo "$BODY" | sed -n 's/.*"storagePath":"\([^"]*\)".*/\1/p')
case "$SP" in *".."*) bad "path traversal in storage path: $SP";; *) ok "storage path is UUID-based (no traversal): $SP";; esac

say "== list attachments =="
LIST=$(jreq GET "/api/applications/$APP/attachments")
echo "$LIST" | grep -q '"id":' && ok "list returns attachment" || bad "list empty: $LIST"
AID=$(echo "$LIST" | first_id)

say "== download =="
D=$(curl -s -o /tmp/downloaded.pdf -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $T" \
  "$BASE/api/applications/$APP/attachments/$AID")
check "download returns 200" "$D" "200"
check "downloaded content matches" "$(cmp -s /tmp/evidence.pdf /tmp/downloaded.pdf && echo same)" "same"

say "== negative: unsupported file type =="
S=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $T" \
  -F 'file=@/tmp/note.txt' "$BASE/api/applications/$APP/attachments")
check "text/plain rejected (400)" "$S" "400"

say "== negative: oversized file (6 MB) =="
dd if=/dev/zero of=/tmp/big.pdf bs=1m count=6 2>/dev/null
S=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $T" \
  -F 'file=@/tmp/big.pdf;type=application/pdf' "$BASE/api/applications/$APP/attachments")
check "oversized file rejected (400)" "$S" "400"

say "== negative: empty file =="
: > /tmp/empty.pdf
S=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $T" \
  -F 'file=@/tmp/empty.pdf;type=application/pdf' "$BASE/api/applications/$APP/attachments")
check "empty file rejected (400)" "$S" "400"

say "== negative: non-owner upload =="
check "advisor login 200" "$(login advisor Advisor@123)" "200"
T=$(xsrf)
S=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H "X-XSRF-TOKEN: $T" \
  -F 'file=@/tmp/evidence.pdf;type=application/pdf' "$BASE/api/applications/$APP/attachments")
check "advisor cannot upload to student's app (403)" "$S" "403"

say "== advisor CAN view (class reviewer) =="
S=$(jst GET "/api/applications/$APP/attachments")
check "advisor list attachments 200" "$S" "200"

say "== delete by owner =="
check "student login 200" "$(login student Student@123)" "200"
S=$(jst DELETE "/api/applications/$APP/attachments/$AID")
check "owner delete returns 204" "$S" "204"
S=$(jst GET "/api/applications/$APP/attachments")
echo "$S" >/dev/null
LIST=$(jreq GET "/api/applications/$APP/attachments")
echo "$LIST" | grep -q '"id":' && bad "attachment still listed after delete" || ok "attachment gone after delete"

say ""
say "RESULT: $PASS passed, $FAIL failed"
exit $FAIL
