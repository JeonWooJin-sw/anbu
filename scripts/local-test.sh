#!/usr/bin/env bash
# 안부 로컬 전체 테스트 도우미 (Docker Compose 래퍼)
# 사용: scripts/local-test.sh <up [fake|google]|down|reset|db|audio|logs>
#   up [fake|google]  DB·백엔드 기동 (기본: .env 설정 또는 fake)
#   down              컨테이너 종료 (데이터 유지)
#   reset             컨테이너를 끄지 않고 DB·음성 데이터만 초기화
#   db                최근 세션 · 질문 · 대답 전사/분류 조회
#   audio             저장된 질문 음성·녹음을 레포 바깥(/tmp/anbu-audio)으로 복사
#   logs              백엔드 로그 최근 100줄
set -euo pipefail

ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
COMPOSE_DIR="$ROOT/infra/local"
ENV_FILE="$COMPOSE_DIR/.env"
AUDIO_OUT="/tmp/anbu-audio"

compose() {
  (cd "$COMPOSE_DIR" && docker compose "$@")
}

env_val() {
  local key="$1" val=""
  val=$(printenv "$key" 2>/dev/null || true)
  if [ -z "$val" ] && [ -f "$ENV_FILE" ]; then
    val=$(tr -d '\r' < "$ENV_FILE" | grep -E "^[[:space:]]*${key}[[:space:]]*=" | tail -n 1 | cut -d= -f2- || true)
    val=$(printf '%s' "$val" | sed -E 's/^[[:space:]]+//; s/[[:space:]]+$//; s/^"(.*)"$/\1/; s/^'\''(.*)'\''$/\1/')
  fi
  printf '%s' "$val"
}

cmd_up() {
  local mode="${1:-}"
  case "$mode" in
    "")
      compose up -d --build --wait
      ;;
    fake)
      ANBU_AI_PROVIDER=fake compose up -d --build --wait
      ;;
    google)
      if [ -z "$(env_val GEMINI_API_KEY)" ] || [ -z "$(env_val GOOGLE_TTS_API_KEY)" ]; then
        echo "google 모드는 GEMINI_API_KEY와 GOOGLE_TTS_API_KEY가 필요합니다." >&2
        echo "infra/local/.env.example을 복사해 infra/local/.env에 키를 넣어 주세요." >&2
        exit 1
      fi
      ANBU_AI_PROVIDER=google compose up -d --build --wait
      ;;
    *)
      echo "알 수 없는 모드: $mode (fake 또는 google)" >&2
      exit 1
      ;;
  esac
  echo ""
  echo "백엔드 준비 완료. 다른 터미널에서 화면을 실행하세요: pnpm dev"
  echo "  - 보호자 앱: http://localhost:5173/guardian/"
  echo "  - 고령자 앱: http://localhost:5174/elder/"
}

cmd_down() {
  compose down
}

cmd_reset() {
  local user
  user=$(env_val DB_USERNAME)
  user="${user:-anbu}"
  compose exec -T postgres psql -v ON_ERROR_STOP=1 -U "$user" -d anbu <<'SQL'
DO $$
DECLARE
  tables text;
BEGIN
  SELECT string_agg(format('%I.%I', schemaname, tablename), ', ')
  INTO tables
  FROM pg_tables
  WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history';
  IF tables IS NOT NULL THEN
    EXECUTE 'TRUNCATE TABLE ' || tables || ' RESTART IDENTITY CASCADE';
  END IF;
END $$;
SQL
  # Git Bash는 /data를 Windows 경로로 바꿔 넘기므로, 컨테이너 안 경로는 그대로 보낸다
  MSYS_NO_PATHCONV=1 compose exec -T backend find /data -mindepth 1 -delete
  echo ""
  echo "컨테이너를 유지한 채 DB·음성 데이터를 초기화했습니다."
  echo "브라우저 콘솔에서도 실행하세요: localStorage.clear(); sessionStorage.clear(); location.reload();"
}

cmd_db() {
  local user
  user=$(env_val DB_USERNAME)
  user="${user:-anbu}"
  compose exec -T postgres psql -U "$user" -d anbu <<'SQL'
\echo '=== sessions ==='
SELECT id, status, result, started_at, ended_at FROM sessions ORDER BY scheduled_at DESC LIMIT 10;
\echo '=== session_questions (최근 세션) ==='
SELECT no, category, source, text, result
FROM session_questions
WHERE session_id = (SELECT id FROM sessions ORDER BY scheduled_at DESC LIMIT 1)
ORDER BY no;
\echo '=== answers (최근 세션) ==='
SELECT question_no, attempt, transcript, answer, risk, next, recording_key
FROM answers
WHERE session_id = (SELECT id FROM sessions ORDER BY scheduled_at DESC LIMIT 1)
ORDER BY question_no, attempt;
SQL
}

cmd_audio() {
  rm -rf "$AUDIO_OUT"
  mkdir -p "$AUDIO_OUT"
  compose cp backend:/data/. "$AUDIO_OUT"
  echo "복사 위치 (레포 바깥): $AUDIO_OUT"
  find "$AUDIO_OUT" -type f | sort || true
  echo ""
  echo "확인 후 삭제하세요: rm -rf $AUDIO_OUT"
}

cmd_logs() {
  compose logs --tail=100 backend
}

case "${1:-}" in
  up)    cmd_up "${2:-}" ;;
  down)  cmd_down ;;
  reset) cmd_reset ;;
  db)    cmd_db ;;
  audio) cmd_audio ;;
  logs)  cmd_logs ;;
  *)     sed -n '2,9p' "$0"; exit 1 ;;
esac
