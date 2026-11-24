#!/usr/bin/env bash
# 보호자로 로그인해 고령자에게 "지금 안부 보내기"(ring-now)를 보낸다. 로컬 테스트용.
# 보호자 앱은 오늘 안부가 끝나면 [지금 보내기]를 숨기므로, 같은 날 다시 보낼 때 쓴다.
#
#   bash scripts/ring-now.sh                          보호자 앱의 테스트 계정 → 첫 번째 고령자
#   EMAIL=… PASSWORD=… bash scripts/ring-now.sh       다른 보호자 계정
#   ELDER=<elderId> bash scripts/ring-now.sh          고령자 지정
#   BASE=http://… bash scripts/ring-now.sh            서버 주소 (기본 http://localhost:8080)
set -euo pipefail

BASE=${BASE:-http://localhost:8080}
EMAIL=${EMAIL:-test-guardian@example.com}
PASSWORD=${PASSWORD:-anbu1234}

# JSON에서 문자열 값 하나를 꺼낸다 (jq 없이). 없으면 빈 문자열
json() { grep -o "\"$1\":\"[^\"]*\"" | head -1 | cut -d'"' -f4 || true; }

TOKEN=$(curl -sS -X POST "$BASE/api/guardian/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}" | json accessToken)
[ -z "$TOKEN" ] && { echo "로그인 실패 ($EMAIL)" >&2; exit 1; }

ELDER=${ELDER:-$(curl -sS "$BASE/api/guardian/elders" -H "Authorization: Bearer $TOKEN" | json elderId)}
[ -z "$ELDER" ] && { echo "등록된 고령자가 없어요" >&2; exit 1; }

curl -sS -X POST "$BASE/api/guardian/elders/$ELDER/sessions/ring-now" -H "Authorization: Bearer $TOKEN"
echo
