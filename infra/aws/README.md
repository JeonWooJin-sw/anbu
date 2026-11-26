# AWS 축소 구성 — 담당 B (전우진)

1~3주차용 **축소 구성**(CloudFront + S3 + ALB + EC2 1대 + RDS Single-AZ)의 설정 기록이다(02-design §4.3). 비밀값은 여기에 없다. 4주차 이중화(F07) 때 이 문서를 고친다.

**진입 주소:** `https://di2bi4j8aj2b.cloudfront.net` (CloudFront 기본 주소, 02-design §4.4)

```
사용자 ──HTTPS──▶ CloudFront ─┬─ /api/*              ──HTTP 80──▶ ALB ──8080──▶ EC2 (Docker 백엔드) ──5432──▶ RDS
                              └─ /elder/* /guardian/* ──OAC──────▶ S3 화면용          │
                                                                    S3 녹음용 ◀─────────┘ (IAM 역할)
```

## 계정 · 리전 · 비용

| 항목 | 값 |
| --- | --- |
| 계정 | 일반 AWS 계정, 무료 플랜(크레딧 사용) — 02-design §4 "일반 AWS 계정" |
| 리전 | `ap-northeast-2` (서울), 가용 영역 a · c |
| 예산 알림 | `anbu-monthly` 월 100달러, **크레딧 제외** 실제 사용량 기준. 실제 50 · 80 · 100%, 예상 100%에서 메일 |
| 태그 | 모든 리소스 `Project=anbu` |

> 무료 플랜은 크레딧을 다 쓰면 계정이 정지된다. 남은 크레딧: `aws freetier get-account-plan-state --region us-east-1`

## 리소스

| 영역 | 이름 | 설정 |
| --- | --- | --- |
| VPC | `anbu-vpc` | `10.0.0.0/16`, DNS 이름 켬. NAT 없음(앱 서버를 퍼블릭에 두는 이유: 02-design §4) |
| 서브넷 | `anbu-public-a` · `anbu-public-c` | `10.0.0.0/24` · `10.0.1.0/24`, 공인 IP 자동, 인터넷 게이트웨이 `anbu-igw`로 나감 |
| | `anbu-private-a` · `anbu-private-c` | `10.0.10.0/24` · `10.0.11.0/24`, 외부 경로 없음 (RDS) |
| 보안 그룹 | `anbu-alb-sg` | 인바운드 80 ← CloudFront 접두사 목록 `pl-22a6434b`만 (규칙 55개로 계산되어 전용 그룹, 02-design §4.4) |
| | `anbu-app-sg` | 인바운드 8080 ← `anbu-alb-sg`만 |
| | `anbu-db-sg` | 인바운드 5432 ← `anbu-app-sg`만 |
| RDS | `anbu-db` | PostgreSQL 17.11, `db.t4g.micro`, gp3 20GB 암호화, Single-AZ, 외부 접근 끔, 백업 1일. DB `anbu` / 사용자 `anbu` |
| S3 화면용 | `anbu-web-473366653756` | 공개 차단, SSE-S3. CloudFront OAC(`anbu-web-oac`)만 읽기 |
| S3 녹음용 | `anbu-rec-473366653756` | 공개 차단, SSE-S3. 수명 주기: `recordings/` · `question-audio/` **2일 뒤 삭제**, `system-audio/` 유지 (02-design §5 저장 경로, NFR-12) |
| ECR | `anbu-backend` | 올릴 때 검사, 최근 10개만 보관. 태그 `main-{커밋}` + `latest` |
| EC2 | `anbu-app-1` | `t4g.small`(arm64) · Amazon Linux 2023, `anbu-public-a`, gp3 20GB 암호화, IMDSv2 필수(홉 2) |
| IAM 역할 | `anbu-ec2-role` | ECR 읽기, SSM 접속, `/anbu` · `/anbu/*` 파라미터 읽기, 녹음 버킷 읽기·쓰기, `anbu` 그룹 스케줄 생성·수정·조회·삭제, `anbu-scheduler-role` 넘기기(`iam:PassRole`, 스케줄러에게만), `anbu-signal` 받기·지우기 |
| ALB | `anbu-alb` | 퍼블릭 a · c, 리스너 HTTP 80 → 대상 그룹 `anbu-tg`(8080) |
| 상태 확인 | `anbu-tg` | `GET /api/actuator/health/liveness` 200, 15초 간격, 정상 2회 · 비정상 3회 (Q-27 상태 확인 주소) |
| CloudFront | `E29TV351DFT8JT` | 아래 표. HTTP → HTTPS 전환, http2 · http3, PriceClass_200 |
| SQS | `anbu-signal` · `anbu-signal-dlq` | 안부 신호 큐(표준, 가시성 120초, 롱폴링 20초, 보관 4일, SSE-SQS). 5번 처리 실패하면 DLQ(보관 14일) (#96) |
| EventBridge Scheduler | 그룹 `anbu` | 매일 `anbu-call-{elderId}`(Asia/Seoul cron) · 일회성 `at(…)`(실행 뒤 삭제). 백엔드가 만든다 |
| IAM 역할 | `anbu-scheduler-role` | 신뢰 주체 `scheduler.amazonaws.com`(이 계정만), `anbu-signal`에 `sqs:SendMessage`만 |
| CloudFront Function | `anbu-spa-rewrite` | 뷰어 요청. 확장자 없는 `/elder/…` · `/guardian/…`를 각 앱 `index.html`로 (02-design §4.1) |

### CloudFront 경로

| 경로 | 원본 | 캐시 | 비고 |
| --- | --- | --- | --- |
| `/api/*` | ALB (HTTP) | 끔 (`CachingDisabled`) | Host 빼고 헤더 · 쿠키 · 쿼리 전달, 모든 메서드, 응답 대기 **60초** (세션 열 때 질문 생성 대비) |
| `/elder/*` · `/guardian/*` | S3 화면용 | `CachingOptimized` | SPA 함수 연결 |
| 그 밖 | S3 화면용 | `CachingOptimized` | |

사용자 지정 오류 응답(404 → `index.html`)은 쓰지 않는다. `/api`의 404까지 바뀌기 때문이다.

## 비밀값

SSM Parameter Store(`ap-northeast-2`)에만 둔다. 레포 · 로그 · 서버 파일에 남기지 않는다.

| 이름 | 종류 | 내용 |
| --- | --- | --- |
| `/anbu/db/url` | String | `jdbc:postgresql://{RDS 주소}:5432/anbu` |
| `/anbu/db/username` | String | `anbu` |
| `/anbu/db/password` | SecureString | RDS 비밀번호 (무작위 32자) |
| `/anbu/ai/gemini-api-key` | SecureString | STT · LLM 키 (`GEMINI_API_KEY`) — 넣으면 실제 AI |
| `/anbu/ai/google-tts-api-key` | SecureString | Chirp 3 HD 키 (`GOOGLE_TTS_API_KEY`) |
| `/anbu/push/vapid-public-key` | String | 푸시 공개키 (`ANBU_PUSH_VAPID_PUBLIC_KEY`, 앱 빌드 `VITE_VAPID_PUBLIC_KEY`) |
| `/anbu/push/vapid-private-key` | SecureString | 푸시 개인키 (`ANBU_PUSH_VAPID_PRIVATE_KEY`) |
| `/anbu/schedule/queue-url` · `queue-arn` · `role-arn` · `group` | String | 넷 다 있으면 `ANBU_SCHEDULE_PROVIDER=aws`와 `ANBU_SCHEDULE_AWS_*`로 넘김 (#96) |

AI 키 두 개가 **모두 있으면** `ANBU_AI_PROVIDER=google`, 하나라도 없으면 `fake`로 뜬다. 키를 넣은 뒤 `deploy`(또는 서버 재시작)만 하면 바뀐다. 넣을 때는 값이 화면 기록에 남지 않게 한다:

```bash
read -rs KEY && aws ssm put-parameter --name /anbu/ai/gemini-api-key --type SecureString --value "$KEY" --overwrite; unset KEY
```

## 서버에서 백엔드가 뜨는 방식

EC2가 켜지면 systemd `anbu-backend.service`가 `/opt/anbu/run.sh`를 실행한다. 두 파일의 원본은 레포의 [`server/`](server/)이고 `deploy`가 서버에 복사한다. `run.sh`는 SSM `/anbu/*`를 한 번에 읽어 **값이 있는 것만** 컨테이너 환경 변수로 넘기고(이름만 넘겨 명령줄에 비밀값이 안 보임), 녹음 · 질문 음성은 `ANBU_STORAGE_BUCKET`(S3 녹음 버킷, #86)에 저장하게 한다. 컨테이너가 죽거나 서버가 재부팅되면 15초 뒤 다시 실행한다. 서버 접속은 SSH 키 없이 **SSM Session Manager**(콘솔 → EC2 → 연결)로 한다.

EC2 역할(`anbu-ec2-role`)의 파라미터 권한은 `parameter/anbu`와 `parameter/anbu/*` 둘 다다. 경로째 읽기(`GetParametersByPath`)는 경로 자체(`/anbu`) 권한이 필요하다.

## 운영 명령

```bash
infra/aws/anbu-aws.sh status   # EC2 · RDS · ALB 대상 상태 + CloudFront 상태 확인 응답
infra/aws/anbu-aws.sh deploy   # 지금 커밋의 backend/ → arm64 이미지 → ECR → server/ 파일 복사 → 서버 재시작 → 정상 확인 (30초쯤 끊김)
infra/aws/anbu-aws.sh web      # 지금 커밋의 두 앱 빌드 → S3 elder/ · guardian/ → CloudFront 캐시 비우기
infra/aws/anbu-aws.sh logs     # 서버의 백엔드 로그 최근 100줄
infra/aws/anbu-aws.sh stop     # EC2 · RDS 끄기 (비용 절약)
infra/aws/anbu-aws.sh start    # EC2 · RDS 켜기 → 정상까지 대기 (RDS 때문에 5~10분)
```

- `web`은 이름에 해시가 붙은 `assets/`만 1년 캐시하고, `index.html` · `sw.js` · `manifest.webmanifest` · 아이콘은 `no-cache`로 올린다(02-design §4.1). 새 화면을 올려도 폰에 예전 화면이 남지 않게 하기 위해서다.
- 배포는 **main 커밋**에서 한다. Mac(Apple Silicon)에서 빌드한 arm64 이미지를 t4g(arm64)에서 그대로 쓴다. x86 인스턴스로 바꾸면 `--platform linux/amd64`로 빌드해야 한다.
- 끄면 서버 · DB 요금은 멈추지만 **ALB와 저장소는 계속 과금**된다. RDS는 꺼진 지 **7일 뒤 자동으로 다시 켜진다**.
- **11/27부터**(팀 내부 사용 · 사용자 테스트)는 정시 안부가 있어 계속 켜 둔다(04 §3.2).

## 아직 안 한 것

- AI 키 값: SSM `/anbu/ai/*`에 넣기 (자리는 `run.sh`에 준비됨, BE-A에게 받음)
- 푸시 · 정시 안부: 키 · 큐 · 스케줄러는 준비됨. 백엔드 #89 · #96이 main에 들어온 뒤 `deploy`하면 동작
- 접속자 IP: CloudFront → ALB를 거치면 백엔드에 CloudFront IP가 보일 수 있다. 연결 번호 시도 제한(#17)이 실제 접속자 IP를 쓰는지 확인
- CloudWatch 로그, main 머지 → 자동 배포, 스케줄 · 큐(EventBridge Scheduler → SQS)

**참고:** [docs/02-design.md §4](../../docs/02-design.md#4-인프라-아키텍처) · [docs/04-execution-plan.md §3.2](../../docs/04-execution-plan.md#32-주차별-일정과-완료-기준)
