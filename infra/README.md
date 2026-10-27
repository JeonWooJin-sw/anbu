# 인프라 — `local/` 담당 B · `aws/` 담당 A (+ 운영 계정 소유자)

| 폴더 | 내용 | 시기 |
| --- | --- | --- |
| `local/` (B) | 로컬 compose(PostgreSQL · Spring · 두 PWA), Vite proxy, 폰 테스트용 HTTPS 안내, Caddy 설정 | 10/28 ~ |
| `aws/` (A) | EC2 · VPC/서브넷 · 보안 그룹 · IAM · CloudWatch, AWS compose · DuckDNS 갱신 | 실배포 11/2 ~ 8 |

- AWS: EC2 1대(Docker Compose: Caddy + Spring), private RDS PostgreSQL, private S3(IAM 역할), DuckDNS
- 예산 규칙
  - 랩 종료 60분 전에 정지한다.
  - EC2와 RDS가 모두 stopped인지 확인한다.
  - RDS는 정지 후 6일 안에 상태를 확인한다.
  - 주간 잔액을 점검하고, $15 이하이면 축소한다.
- **AWS 키를 커밋하거나 CI에 저장하지 않는다.**

**참고:** 개발기획서 v4 10장 · [배포 런북 초안](../docs/deploy-runbook-draft.md)
