# 인프라 — 담당 B (전우진)

| 폴더 | 내용 | 시기 |
| --- | --- | --- |
| `local/` | 로컬 Docker Compose(PostgreSQL · Spring Boot), 폰 테스트(USB + `adb reverse`) 안내. Vite proxy는 각 앱의 `vite.config.ts` | 1주차 ~ |
| `aws/` | AWS 서울 리전(`ap-northeast-2`) CloudFront + S3 + ALB + EC2 + RDS + EventBridge + SQS 설정 | 1주차(축소) · 4주차(이중화) |

- **아키텍처 구성 (`docs/02-design.md §4`)**
  - 진입점: CloudFront (`/elder/*`, `/guardian/*` → 정적 S3 / `/api/*` → ALB)
  - 개발 기간(1~3주차): 축소 구성(앱 서버 EC2 1대 + RDS Single-AZ) 배포로 HTTPS 마이크·웹 푸시 검증
  - 4주차: 가용 영역 2개 분산(EC2 Auto Scaling 최소 2대 + RDS Multi-AZ) 확장 (배포는 사용자 테스트의 안부 시각을 피한다) / 5주차 초(12/10~12/11): 장애 전환 검증
  - 비동기·저장소: EventBridge Scheduler → SQS, S3(녹음 암호화 보관 및 48시간 만료 규칙), CloudWatch 로그
- **AWS 키·비밀값을 커밋하거나 CI에 저장하지 않는다.**

**참고:** [docs/02-design.md §4](../docs/02-design.md#4-인프라-아키텍처)
