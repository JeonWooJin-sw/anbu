#!/usr/bin/env bash
# 안부 AWS 축소 구성 운영 명령 — 담당 B (전우진)
# 사용: infra/aws/anbu-aws.sh <status|start|stop|deploy|web|logs>
#   status  EC2 · RDS · ALB 대상 상태와 CloudFront 상태 확인 주소 응답
#   start   EC2와 RDS를 켜고 상태 확인이 통과할 때까지 기다린다
#   stop    EC2와 RDS를 끈다 (비용 절약. ALB는 끌 수 없어 계속 과금)
#   deploy  지금 커밋의 backend/를 arm64 이미지로 ECR에 올리고, server/ 파일을 서버에 복사한 뒤 다시 실행한다
#   web     지금 커밋의 두 앱을 빌드해 S3에 올리고 CloudFront 캐시를 비운다
#   logs    서버의 백엔드 로그 최근 100줄
# 필요: AWS CLI(anbu 계정 자격 증명), deploy는 Docker. 리소스 값은 README.md 참고.
set -euo pipefail
export AWS_REGION=ap-northeast-2

CF_DOMAIN=di2bi4j8aj2b.cloudfront.net
CF_ID=E29TV351DFT8JT
WEB_BUCKET=anbu-web-473366653756
HEALTH="https://${CF_DOMAIN}/api/actuator/health/liveness"
HERE="$(cd "$(dirname "$0")" && pwd)"
DB_ID=anbu-db
TG_NAME=anbu-tg
REPO=anbu-backend

ec2_id() {
  aws ec2 describe-instances \
    --filters Name=tag:Name,Values=anbu-app-1 Name=instance-state-name,Values=pending,running,stopping,stopped \
    --query 'Reservations[0].Instances[0].InstanceId' --output text
}
tg_arn() { aws elbv2 describe-target-groups --names "$TG_NAME" --query 'TargetGroups[0].TargetGroupArn' --output text; }
db_status() { aws rds describe-db-instances --db-instance-identifier "$DB_ID" --query 'DBInstances[0].DBInstanceStatus' --output text; }
target_state() { aws elbv2 describe-target-health --target-group-arn "$(tg_arn)" --query 'TargetHealthDescriptions[0].TargetHealth.State' --output text; }

# SSM Run Command로 서버에서 명령을 실행하고 출력을 보여 준다 (SSH 키 없이)
on_server() {
  local id cmd params
  id=$(ec2_id)
  params=$(python3 -I -c 'import json,sys; print(json.dumps({"commands": [sys.argv[1]]}))' "$1")
  cmd=$(aws ssm send-command --instance-ids "$id" --document-name AWS-RunShellScript \
        --parameters "$params" --query Command.CommandId --output text)
  aws ssm wait command-executed --command-id "$cmd" --instance-id "$id" 2>/dev/null || true
  aws ssm get-command-invocation --command-id "$cmd" --instance-id "$id" \
    --query StandardOutputContent --output text
}

# 레포의 server/ 파일(run.sh, systemd 유닛)을 서버에 복사한다
push_server_files() {
  local run unit
  run=$(base64 < "$HERE/server/run.sh" | tr -d '\n')
  unit=$(base64 < "$HERE/server/anbu-backend.service" | tr -d '\n')
  on_server "echo $run | base64 -d > /opt/anbu/run.sh && chmod 700 /opt/anbu/run.sh && echo $unit | base64 -d > /etc/systemd/system/anbu-backend.service && systemctl daemon-reload && echo 서버 파일 갱신"
}

require_clean() {
  local root="$1" path="$2"
  if ! git -C "$root" diff --quiet HEAD -- "$path"; then
    echo "$path 에 커밋하지 않은 변경이 있다. 커밋된 코드만 배포한다." >&2
    exit 1
  fi
}

wait_healthy() {
  echo "ALB 상태 확인 통과를 기다리는 중 (최대 10분)..."
  for _ in $(seq 1 60); do
    [ "$(target_state)" = "healthy" ] && { echo "정상: $(curl -s "$HEALTH")"; return 0; }
    sleep 10
  done
  echo "10분 안에 정상이 되지 않았다. '$0 logs'로 로그를 본다." >&2
  return 1
}

cmd_status() {
  local id; id=$(ec2_id)
  echo "EC2 ($id): $(aws ec2 describe-instances --instance-ids "$id" --query 'Reservations[0].Instances[0].State.Name' --output text)"
  echo "RDS ($DB_ID): $(db_status)"
  echo "ALB 대상: $(target_state)"
  echo "상태 확인: $(curl -s -m 10 -o /dev/null -w '%{http_code}' "$HEALTH")  ($HEALTH)"
}

cmd_start() {
  local id; id=$(ec2_id)
  [ "$(db_status)" = "stopped" ] && aws rds start-db-instance --db-instance-identifier "$DB_ID" >/dev/null
  aws ec2 start-instances --instance-ids "$id" >/dev/null
  echo "RDS가 켜지기를 기다리는 중 (5~10분)..."
  aws rds wait db-instance-available --db-instance-identifier "$DB_ID"
  aws ec2 wait instance-running --instance-ids "$id"
  wait_healthy
}

cmd_stop() {
  local id; id=$(ec2_id)
  aws ec2 stop-instances --instance-ids "$id" >/dev/null && echo "EC2 끄는 중"
  if [ "$(db_status)" = "available" ]; then
    aws rds stop-db-instance --db-instance-identifier "$DB_ID" >/dev/null && echo "RDS 끄는 중"
  else
    echo "RDS가 available 상태가 아니라 끄지 않았다 ($(db_status))"
  fi
  echo "주의: RDS는 꺼진 지 7일이 지나면 AWS가 자동으로 다시 켠다. ALB는 계속 과금된다."
}

cmd_deploy() {
  local root sha uri
  root=$(git rev-parse --show-toplevel)
  require_clean "$root" backend
  require_clean "$root" infra/aws/server
  sha=$(git -C "$root" rev-parse --short HEAD)
  uri="$(aws sts get-caller-identity --query Account --output text).dkr.ecr.${AWS_REGION}.amazonaws.com/${REPO}"
  echo "배포할 커밋: $sha ($(git -C "$root" branch --show-current))"
  docker build --platform linux/arm64 -t "${uri}:main-${sha}" -t "${uri}:latest" "$root/backend"
  aws ecr get-login-password | docker login --username AWS --password-stdin "${uri%%/*}"
  docker push -q "${uri}:main-${sha}"
  docker push -q "${uri}:latest"
  push_server_files
  on_server "systemctl restart anbu-backend" >/dev/null
  # ALB 상태는 몇십 초 늦게 바뀌므로, 서버 안에서 새 컨테이너가 응답할 때까지 직접 본다
  echo "새 컨테이너가 뜨기를 기다리는 중 (최대 3분)..."
  for _ in $(seq 1 18); do
    sleep 10
    if [ "$(on_server "curl -s -o /dev/null -w '%{http_code}' localhost:8080/api/actuator/health/liveness")" = "200" ]; then
      wait_healthy
      return
    fi
  done
  echo "3분 안에 새 컨테이너가 응답하지 않았다. '$0 logs'로 로그를 본다." >&2
  exit 1
}

cmd_web() {
  local root vapid app dist
  root=$(git rev-parse --show-toplevel)
  require_clean "$root" apps
  require_clean "$root" packages
  echo "배포할 커밋: $(git -C "$root" rev-parse --short HEAD) ($(git -C "$root" branch --show-current))"
  # 푸시 공개키는 앱 빌드에 들어간다 (#89). 없으면 빈 값으로 빌드한다
  vapid=$(aws ssm get-parameter --name /anbu/push/vapid-public-key --query Parameter.Value --output text 2>/dev/null || true)
  (cd "$root" && pnpm install --frozen-lockfile && VITE_VAPID_PUBLIC_KEY="$vapid" pnpm build)
  for app in elder guardian; do
    dist="$root/apps/${app}-pwa/dist"
    # 이름에 해시가 붙은 assets/는 오래 캐시, 나머지(index.html · sw.js · manifest · 아이콘)는 매번 확인 (02-design §4.1)
    if [ -d "$dist/assets" ]; then
      aws s3 sync "$dist/assets" "s3://$WEB_BUCKET/$app/assets" --delete \
        --cache-control "public,max-age=31536000,immutable"
    fi
    aws s3 sync "$dist" "s3://$WEB_BUCKET/$app" --delete --exclude "assets/*" --cache-control "no-cache"
    if [ -f "$dist/manifest.webmanifest" ]; then
      aws s3 cp "$dist/manifest.webmanifest" "s3://$WEB_BUCKET/$app/manifest.webmanifest" \
        --cache-control "no-cache" --content-type "application/manifest+json"
    fi
  done
  aws cloudfront create-invalidation --distribution-id "$CF_ID" --paths "/elder/*" "/guardian/*" \
    --query Invalidation.Id --output text >/dev/null
  echo "화면 배포 완료: https://$CF_DOMAIN/guardian/ · https://$CF_DOMAIN/elder/"
}

cmd_logs() { on_server "journalctl -u anbu-backend -n 100 --no-pager -o cat"; }

case "${1:-}" in
  status) cmd_status ;;
  start)  cmd_start ;;
  stop)   cmd_stop ;;
  deploy) cmd_deploy ;;
  web)    cmd_web ;;
  logs)   cmd_logs ;;
  *) sed -n '2,11p' "$0"; exit 1 ;;
esac
