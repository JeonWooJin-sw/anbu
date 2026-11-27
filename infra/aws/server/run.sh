#!/bin/bash
# 앱 서버(EC2)에서 백엔드 컨테이너를 실행한다. systemd anbu-backend.service가 부른다.
# 서버 위치: /opt/anbu/run.sh — 레포의 이 파일을 `infra/aws/anbu-aws.sh deploy`가 서버에 복사한다.
#
# SSM Parameter Store(/anbu/*)에서 값을 읽어, 있는 것만 컨테이너 환경 변수로 넘긴다.
# 비밀값은 파일이나 명령줄 인자에 남기지 않는다 (docker run -e 이름만 넘김).
#   /anbu/db/url · username · password      필수
#   /anbu/ai/gemini-api-key · google-tts-api-key   둘 다 있으면 ANBU_AI_PROVIDER=google, 아니면 fake
#   /anbu/push/vapid-public-key · vapid-private-key 있으면 푸시 발송 (#89)
#   /anbu/schedule/queue-url · queue-arn · role-arn · group   모두 있으면 ANBU_SCHEDULE_PROVIDER=aws (#96)
set -euo pipefail

REGION=ap-northeast-2
ACCOUNT=473366653756
IMAGE="${ACCOUNT}.dkr.ecr.${REGION}.amazonaws.com/anbu-backend:latest"
RECORDINGS_BUCKET="anbu-rec-${ACCOUNT}"

# /anbu 아래 값을 한 번에 읽는다 (이름<TAB>값)
PARAMS="$(aws ssm get-parameters-by-path --region "$REGION" --path /anbu --recursive --with-decryption \
  --query 'Parameters[].[Name,Value]' --output text)"
param() { awk -F '\t' -v n="$1" '$1 == n { print $2 }' <<<"$PARAMS"; }

export DB_URL="$(param /anbu/db/url)"
export DB_USERNAME="$(param /anbu/db/username)"
export DB_PASSWORD="$(param /anbu/db/password)"
if [ -z "$DB_URL" ] || [ -z "$DB_USERNAME" ] || [ -z "$DB_PASSWORD" ]; then
  echo "SSM /anbu/db/* 값이 없다" >&2
  exit 1
fi

export GEMINI_API_KEY="$(param /anbu/ai/gemini-api-key)"
export GOOGLE_TTS_API_KEY="$(param /anbu/ai/google-tts-api-key)"
if [ -n "$GEMINI_API_KEY" ] && [ -n "$GOOGLE_TTS_API_KEY" ]; then
  export ANBU_AI_PROVIDER=google
else
  export ANBU_AI_PROVIDER=fake
fi

export ANBU_PUSH_VAPID_PUBLIC_KEY="$(param /anbu/push/vapid-public-key)"
export ANBU_PUSH_VAPID_PRIVATE_KEY="$(param /anbu/push/vapid-private-key)"

# 매일 안부 · 일회성 신호는 EventBridge Scheduler → SQS (#96). 넷 다 있어야 aws, 아니면 백엔드 기본값(local)
export ANBU_SCHEDULE_AWS_QUEUE_URL="$(param /anbu/schedule/queue-url)"
export ANBU_SCHEDULE_AWS_QUEUE_ARN="$(param /anbu/schedule/queue-arn)"
export ANBU_SCHEDULE_AWS_ROLE_ARN="$(param /anbu/schedule/role-arn)"
export ANBU_SCHEDULE_AWS_GROUP="$(param /anbu/schedule/group)"
export ANBU_SCHEDULE_PROVIDER=""
if [ -n "$ANBU_SCHEDULE_AWS_QUEUE_URL" ] && [ -n "$ANBU_SCHEDULE_AWS_QUEUE_ARN" ] \
   && [ -n "$ANBU_SCHEDULE_AWS_ROLE_ARN" ] && [ -n "$ANBU_SCHEDULE_AWS_GROUP" ]; then
  ANBU_SCHEDULE_PROVIDER=aws
fi

# 녹음 · 질문 음성은 S3 녹음 버킷 (#86). 자격 증명은 EC2 역할, 컨테이너는 IMDSv2(홉 2)로 받는다
export ANBU_STORAGE_BUCKET="$RECORDINGS_BUCKET"
export AWS_REGION="$REGION"

# 값이 있는 변수만 넘긴다 (빈 값을 넘기면 애플리케이션 기본값을 덮어쓴다)
ENV_ARGS=()
for name in DB_URL DB_USERNAME DB_PASSWORD ANBU_AI_PROVIDER GEMINI_API_KEY GOOGLE_TTS_API_KEY \
            ANBU_PUSH_VAPID_PUBLIC_KEY ANBU_PUSH_VAPID_PRIVATE_KEY ANBU_STORAGE_BUCKET AWS_REGION \
            ANBU_SCHEDULE_PROVIDER ANBU_SCHEDULE_AWS_QUEUE_URL ANBU_SCHEDULE_AWS_QUEUE_ARN \
            ANBU_SCHEDULE_AWS_ROLE_ARN ANBU_SCHEDULE_AWS_GROUP; do
  if [ -n "${!name}" ]; then ENV_ARGS+=(-e "$name"); fi
done
echo "AI=${ANBU_AI_PROVIDER} 푸시=$([ -n "$ANBU_PUSH_VAPID_PRIVATE_KEY" ] && echo 켬 || echo 끔) 예약=${ANBU_SCHEDULE_PROVIDER:-local} 녹음=s3://${RECORDINGS_BUCKET}"

aws ecr get-login-password --region "$REGION" | docker login --username AWS --password-stdin "${IMAGE%%/*}" >/dev/null
docker pull -q "$IMAGE"
docker rm -f anbu-backend 2>/dev/null || true
exec docker run --rm --name anbu-backend -p 8080:8080 "${ENV_ARGS[@]}" \
  --log-opt max-size=10m --log-opt max-file=3 "$IMAGE"
