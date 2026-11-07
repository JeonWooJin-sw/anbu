# 안부 — 고령자 음성 안부 확인 서비스

> 보호자가 정한 시간에 어르신 폰(PWA)으로 안부 알림이 온다. AI가 음성으로 묻고 대답을 구조화해 기록하며, 보호자에게 알릴지는 서버 규칙표가 판정한다.

클라우드 프로젝트 D조 · 지도 교수 김재홍 교수님

**현재 상태: 기획 완료 · 개발 직전.** 이 레포에는 아직 코드가 없다. 기획 문서, 폴더 뼈대, 협업 규칙만 있다.

## 처음 읽는 순서

| 순서 | 문서 | 내용 |
| --- | --- | --- |
| 1 | [팀원용 요약본](docs/team-summary.md) | 전체 흐름과 담당. 가장 먼저 읽는다 |
| 2 | [CONTRIBUTING.md](CONTRIBUTING.md) | 브랜치·PR·계약 변경 규칙 |
| 3 | [개발기획서 v4](docs/dev-spec-v4.md) | 배경과 판단 근거. 전부 외우지 말고 요약본 8번 표에서 자기 절만 찾아 읽는다 |
| 4 | [결정 기록](docs/decisions/) | 10/4 회의 확정 M-01~03 |
| 5 | [연결점 12개](docs/connection-points.md) | 네 명의 코드가 만나는 지점. W1 회의에서 확정 |
| 6 | [중간 개발기획서](docs/dev-plan-midterm.md) | **11/12 중간 발표까지의 범위·순서**와 최종까지 이어지는 방법 |
| 7 | [기능 노트](docs/features/) | 기능을 맡은 사람이 직접 쓰는 한 장짜리 설계. 내 기능을 시작할 때 쓴다 |

참고 자료
- [제품기획서](docs/product-spec.md)
- [스펙 보고서 (10/8 제출)](docs/spec-report.pdf)
- [스펙 발표 자료](docs/spec-presentation.pptx)
- [배포 런북 초안](docs/deploy-runbook-draft.md)
- 아키텍처 그림: [인프라](docs/architecture/infra.png), [소프트웨어](docs/architecture/software.png)
  - ⚠ 10/4 회의 전에 그린 그림이다. "질문 음성 미리 생성", "통화 중에는 생성하지 않음", "매일 최대 7문항" 같은 표현은 옛 설계다. 현재 기준은 [결정 0002](docs/decisions/0002-realtime-question-generation.md)를 따른다.

v4 끝의 참고 목록에 있는 이전 판(v1·v2·v2.1)과 리서치 문서는 혼동을 막으려고 레포에 넣지 않았다.

## 문서의 무게 — 무엇이 정해졌고 무엇이 바꿀 수 있는가

| 무게 | 무엇 | 바꾸는 방법 |
| --- | --- | --- |
| **확정** | 회의 결정 [M-01~03](docs/decisions/), 승인된 공용 계약(`packages/contracts`), 팀이 합의한 중간 범위 | 회의 + 결정 기록 |
| **팀 규칙 (초안)** | [CONTRIBUTING](CONTRIBUTING.md) 핵심 5개, [PR 도우미 규칙](.github/advisor-rules.yml) | 그 파일을 고치는 PR |
| **제안** | 개발기획서 v4와 중간 개발기획서의 구현 세부(화면 구성, 내부 구조, 숫자 초안 등) | 기능 노트나 PR의 "기획서와 다른 점"에 이유를 적고 진행 |
| **각자 결정** | 컴포넌트·클래스 구조, 라이브러리, 구현 방법 | 맡은 사람이 정한다 |

문서끼리 다르면 **결정 기록 → 승인된 계약 → 중간 개발기획서(중간 범위) → 개발기획서 v4 → 나머지** 순서로 따른다.

## 역할

| 역할 | 맡는 곳 | GitHub |
| --- | --- | --- |
| FE/Infra A · 어르신 앱 + AWS 리소스 | `apps/elder-pwa`, `infra/aws`(EC2·VPC·보안 그룹·IAM·CloudWatch) | @ |
| FE/Infra B · 보호자 앱 + 배포 자동화 | `apps/guardian-pwa`, `infra/local`, `scripts`, `.github`(Compose·Caddy·HTTPS·Actions) | @ |
| BE-A · AI·대화 | `backend`의 call · dialog · generation · provider | @Kangminseong1 |
| BE-B · 데이터·일정 | `backend`의 guardian · elder · pairing · schedule · notification · rules · summary | @ahyeon24 |
| 운영 계정 소유자 | AWS Learner Lab 배포 계정 (4명 중 1명 겸임) | @ |

역할 분담은 10/15 회의안 기준이다. PWA 초기 설정·푸시 구조·AWS 배포 검증은 A와 B가 함께 한다.

> **첫 과제:** 자기 GitHub 아이디를 위 표, [`.github/CODEOWNERS`](.github/CODEOWNERS), [`dashboard/team.json`](dashboard/team.json)에 넣는 PR을 하나씩 올린다. PR 템플릿, 리뷰, squash 머지를 개발 전에 한 번 연습하는 용도다.

## 일정 (중간 발표까지)

| 기간 | 목표 |
| --- | --- |
| 10/28 – 11/1 | 모델 PoC · 한 턴 음성 왕복(목 서버) + 명세 · 메인 플로우 화면 · 계약 v1 · DB 1차 (로컬) |
| 11/2 – 11/4 | 설정(질병·고정·시간) · 정시 푸시 · **한 턴 왕복** (실제 모델, 로컬) |
| 11/5 – 11/8 | **3~4턴** · 요약 · 보호자 결과 · AWS 배포 · 11/6 시연 방식 결정 |
| 11/9 – 11/12 | 11/10 기능 동결 · 리허설 · **11/12 중간 발표** |
| 이후 | 11/16 – 12/17 기능 스위치를 하나씩 켜며 최종까지 → 12/17 최종 발표 |

**중간 발표 MVP (9주차 회의):** 보호자가 *질병 · 고정 질문 설정 → 어르신 기기 알림 → 통화 → 3~4턴 대화(설정한 질병·고정 질문 반영) → 보호자 화면에서 요약*까지 끝까지 동작한다. 후속 질문은 하지 않는다. 포함·제외 범위와 자세한 일정은 [중간 개발기획서](docs/dev-plan-midterm.md)를 따른다.

## 개발 현황 대시보드

`node scripts/dashboard.mjs`를 실행하면 최신 기록을 받아 [`dashboard/index.html`](dashboard/index.html)을 연다.

- **중간 MVP · 최종 MVP** 진행률(링), 마일스톤 속도, 목표까지의 경로를 보여 준다.
- 사람마다 **다음에 하면 좋은 일**을 이유와 함께 추천한다. 추천이고, 다르게 가도 된다.
- 목표는 [`dashboard/goals.js`](dashboard/goals.js)에 있다. 작업을 미리 쪼개지 않고 목표만 정해 둔다.
- 기록은 PR · 이슈 템플릿의 **목표 항목** 칸(`G04 완료` 등)에서 자동으로 쌓인다. main에는 커밋하지 않고 `dashboard-data` 브랜치에 올라가서 충돌이 없다.
- 기록이 없을 때는 화면의 **예시로 보기**로 시작 전 · 한 명 진행 · 중간쯤 · 완료 상태를 미리 볼 수 있다.

자세한 내용은 [dashboard/README.md](dashboard/README.md).

## 폴더

개발기획서 v4 2.5절의 저장소 구조를 따른다. 지금은 폴더마다 README 한 장만 있다.

```
anbu/
├─ apps/elder-pwa/        어르신 PWA                        (A)
├─ apps/guardian-pwa/     보호자 PWA                        (B)
├─ packages/contracts/    OpenAPI · JSON Schema · 생성 TS   (전원)
├─ packages/catalog/      관찰 항목 · 대답 틀 · 규칙 · 프롬프트 (BE-A · BE-B)
├─ packages/ui/           두 앱 공용 접근성 컴포넌트          (A · B)
├─ backend/               Spring Boot 단일 앱                (BE-A · BE-B)
├─ infra/local/           로컬 compose · Vite proxy          (B)
├─ infra/aws/             AWS compose · Caddyfile             (B + 운영 계정 소유자)
├─ scripts/               dashboard.mjs(기록 받기) · 이후 deploy · pause · backup 등 (B)
├─ evaluation/            합성 세트 · 녹음 테스트 · 결과        (BE-A)
├─ poc/                   앱과 분리된 PoC · 목 서버 (one-turn: 한 턴 음성 왕복) (A)
├─ dashboard/             개발 현황 대시보드 · 목표(goals.js) · 팀(team.json)
├─ docs/                  기획 문서 · 결정 · 연결점 · 그림
│  ├─ decisions/          결정 기록 (ADR)
│  ├─ deployment/         권한 · 비용 · 기동 · 정지 · 복구 기록
│  └─ test-runs/          실기기 · 통합 · 리허설 기록
├─ docs/features/         기능 노트 (맡은 사람이 작성)
├─ AGENTS.md · CLAUDE.md  AI 코딩 도구 지침
└─ .github/               PR · 이슈 템플릿, CODEOWNERS, PR 도우미
```

## 규칙 요약

[CONTRIBUTING](CONTRIBUTING.md)의 **핵심 5개**만 지키면 나머지는 자유다. 모두 초안이고 첫 회의에서 같이 고친다.

1. main에 직접 push하지 않는다. 작업 브랜치 → PR → 리뷰 1명.
2. PR은 작게(1~3일, 400줄 안쪽). 템플릿 칸을 채운다(목표 항목은 `G04 완료`처럼).
3. 내 폴더 밖을 고치면 그 담당자 리뷰를 받는다.
4. 공용 계약(API·상태값)은 `contract/` 브랜치로만 바꾼다.
5. 키·`.env`·실제 녹음·대화 원문은 올리지 않는다.

PR을 올리면 **PR 도우미**가 돈다. 다른 사람 코드를 깨뜨리는 것만 막고(`guard`), 나머지는 기획서 근거와 함께 **추천 댓글**만 단다(`advise`). AI 코딩 도구는 [`AGENTS.md`](AGENTS.md)를 따라 기획서와 다른 요청이면 차이와 추천안을 먼저 보여 준다.

레포 관리자 설정은 [docs/github-setup.md](docs/github-setup.md), 첫 회의 안건은 [docs/kickoff-agenda.md](docs/kickoff-agenda.md)를 본다.
