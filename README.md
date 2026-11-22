# 안부 — 고령자 음성 안부 확인 서비스

> 보호자가 정한 시간에 어르신 폰(PWA)으로 안부 알림이 온다. AI가 음성으로 묻고 대답을 구조화해 기록하며, 보호자에게 알릴지는 서버 규칙표가 판정한다.

클라우드 프로젝트 D조 · 지도 교수 김재홍 교수님

**현재 상태: 기획·설계·명세 완료 · 구현 준비.** 이 레포에는 문서, 폴더 뼈대, 협업 규칙이 정리되어 있다.

## 처음 읽는 순서

| 순서 | 문서 | 내용 |
| --- | --- | --- |
| 1 | [문서 색인](docs/README.md) | 기획·설계·명세 전체 구조, 식별자 규칙, 미결 사항 표 |
| 2 | [CONTRIBUTING.md](CONTRIBUTING.md) | 브랜치·PR·계약 변경 규칙 |
| 3 | [01. 기획](docs/01-planning.md) · [02. 설계](docs/02-design.md) · [03. 명세](docs/03-spec.md) · [04. 수행 계획](docs/04-execution-plan.md) | 무엇을(기획), 어떤 구조로(설계), 어떤 계약으로(명세), 언제·누가·어떻게(수행 계획) |
| 4 | [판정값 정리](docs/open-judgment-values.md) | 미확정 판정·분류 기준 |
| 5 | [연결점 12개](docs/connection-points.md) | 네 명의 코드·인프라가 만나는 지점 |
| 6 | [기능 노트](docs/features/) | 기능을 맡은 사람이 직접 쓰는 한 장짜리 설계. 내 기능을 시작할 때 쓴다 |

시각 자료(아키텍처·화면 흐름·시퀀스·시안)는 [`docs/assets/`](docs/assets/)에 있다.

## 문서의 무게 — 무엇이 정해졌고 무엇이 바꿀 수 있는가

| 무게 | 무엇 | 바꾸는 방법 |
| --- | --- | --- |
| **확정** | 승인된 공용 계약(`packages/contracts`), [명세·설계·기획 확정 항목](docs/README.md#확정됨) | 팀 합의 후 문서·계약 PR |
| **팀 규칙** | [CONTRIBUTING](CONTRIBUTING.md) 핵심 5개, [PR 도우미 규칙](.github/advisor-rules.yml) | 그 파일을 고치는 PR |
| **제안** | 미확정 세부 항목([판정값](docs/open-judgment-values.md), [미결 사항](docs/README.md#미결-사항)) | 기능 노트나 PR의 "기획서와 다른 점"에 이유를 적고 진행 |
| **각자 결정** | 컴포넌트·클래스 구조, 라이브러리, 구현 방법 | 맡은 사람이 정한다 |

문서끼리 다르면 **명세(`03-spec`) → 설계(`02-design`) → 기획(`01-planning`) → 승인된 계약 → 기능 노트** 순서로 구체적인 쪽을 우선한다.

## 역할

| 역할 | 맡는 곳 | GitHub |
| --- | --- | --- |
| A · 프론트엔드 (모희주) | `apps/elder-pwa`, `apps/guardian-pwa`, `packages/ui` | @heejudy |
| B · 인프라 (전우진) | `infra/local`, `infra/aws`, `scripts`, `.github` | @JeonWooJin-sw |
| BE-A · 백엔드 1 (강민성) | `backend`(음성 대화·질문 생성·대화 분석·AI 어댑터·요약 생성) | @Kangminseong1 |
| BE-B · 백엔드 2 (심아현) | `backend`(계정 관리·일정·알림·규칙 판정·요약 조회), `packages/catalog` | @ahyeon24 |

> **첫 과제:** 아직 비어 있는 GitHub 아이디를 위 표, [`.github/CODEOWNERS`](.github/CODEOWNERS), [`dashboard/team.json`](dashboard/team.json)에 넣는 PR을 올린다.

## 일정

일정과 주차별 목표는 [04-execution-plan.md §3](docs/04-execution-plan.md#3-일정)을 본다.

## 로컬 실행 (프론트)

Node 20 이상이 필요하다. pnpm은 corepack으로 켠다(버전은 `package.json`의 `packageManager`를 따른다).

```bash
corepack enable          # 처음 한 번
pnpm install
pnpm dev                 # 보호자 http://localhost:5173/guardian/ · 고령자 http://localhost:5174/elder/
```

| 명령 | 하는 일 |
| --- | --- |
| `pnpm dev` | 두 앱을 같이 띄운다. 하나만 띄우려면 `pnpm dev:guardian` · `pnpm dev:elder` |
| `pnpm check` | 두 앱 TypeScript 검사 (strict) |
| `pnpm build` | 두 앱 빌드 (`apps/*/dist`) |

- 앱은 API를 상대 경로 `/api/...`로 부른다. 로컬에서는 Vite proxy가 `/api`를 `http://localhost:8080`(백엔드)으로 넘긴다. 배포에서는 CloudFront가 같은 일을 한다([02-design §4.1](docs/02-design.md#41-요청-처리-흐름)).
- 백엔드가 꺼져 있으면 `/api` 요청만 실패하고 화면은 뜬다.

## 개발 현황 대시보드

`node scripts/dashboard.mjs`를 실행하면 최신 기록을 받아 [`dashboard/index.html`](dashboard/index.html)을 연다.

- **전체 MVP** 진행률(링), 마일스톤 속도, 목표까지의 경로를 보여 준다.
- 사람마다 **다음에 하면 좋은 일**을 이유와 함께 추천한다. 추천이고, 다르게 가도 된다.
- 목표는 [`dashboard/goals.js`](dashboard/goals.js)에 있다. 작업을 미리 쪼개지 않고 목표만 정해 둔다.
- 기록은 PR · 이슈 템플릿의 **목표 항목** 칸(`G04 완료` 등)에서 자동으로 쌓인다. main에는 커밋하지 않고 `dashboard-data` 브랜치에 올라가서 충돌이 없다.
- 기록이 없을 때는 화면의 **예시로 보기**로 시작 전 · 한 명 진행 · 중간쯤 · 완료 상태를 미리 볼 수 있다.

자세한 내용은 [dashboard/README.md](dashboard/README.md).

## 폴더

```
anbu/
├─ apps/elder-pwa/        어르신 PWA                        (A)
├─ apps/guardian-pwa/     보호자 PWA                        (A)
├─ packages/contracts/    OpenAPI · JSON Schema · 생성 TS   (전원)
├─ packages/catalog/      규칙 · 대체 문장 · 프롬프트           (BE-A · BE-B)
├─ packages/ui/           두 앱 공용 접근성 컴포넌트          (A)
├─ backend/               Spring Boot 단일 앱                (BE-A · BE-B)
├─ infra/local/           로컬 compose · Vite proxy          (B)
├─ infra/aws/             AWS 이중화 인프라 설정              (B)
├─ scripts/               dashboard.mjs(기록 받기) · 배포·운영 스크립트 (B)
├─ poc/                   앱과 분리된 PoC · 목 서버 (one-turn: 한 턴 음성 왕복) (A · BE-A)
├─ dashboard/             개발 현황 대시보드 · 목표(goals.js) · 팀(team.json)
├─ docs/                  기획·설계·명세·수행 계획 문서 및 보조 자료
│  ├─ 01-planning.md      기획 문서 (개요·고객·시나리오·요구사항)
│  ├─ 02-design.md        설계 문서
│  ├─ 03-spec.md          구현 계약·명세 문서
│  ├─ 04-execution-plan.md 수행 계획 문서 (현황·백로그·일정·역할·KPI·추적표)
│  ├─ README.md           문서 색인 · 미결 사항 표
│  ├─ open-judgment-values.md  판정값 미확정 항목
│  ├─ connection-points.md 연결점 12개
│  ├─ assets/             다이어그램·화면 시안 이미지 (fig01~fig10)
│  ├─ features/           기능 노트 (맡은 사람이 작성)
│  └─ test-runs/          실기기 · 통합 · 리허설 기록
├─ AGENTS.md · CLAUDE.md  AI 코딩 도구 지침
└─ .github/               PR · 이슈 템플릿, CODEOWNERS, PR 도우미
```

## 규칙 요약

[CONTRIBUTING](CONTRIBUTING.md)의 **핵심 5개**만 지키면 나머지는 자유다.

1. main에 직접 push하지 않는다. 작업 브랜치 → PR → 리뷰 1명.
2. PR은 작게(1~3일, 400줄 안쪽). 템플릿 칸을 채운다(목표 항목은 `G04 완료`처럼).
3. 내 폴더 밖을 고치면 그 담당자 리뷰를 받는다.
4. 공용 계약(API·상태값)은 `contract/` 브랜치로만 바꾼다.
5. 키·`.env`·실제 녹음·대화 원문은 올리지 않는다.

PR을 올리면 **PR 도우미**가 돈다. 다른 사람 코드를 깨뜨리는 것만 막고(`guard`), 나머지는 기획·설계·명세 근거와 함께 **추천 댓글**만 단다(`advise`). AI 코딩 도구는 [`AGENTS.md`](AGENTS.md)를 따라 문서와 다른 요청이면 차이와 추천안을 먼저 보여 준다.

레포 관리자 설정은 [docs/github-setup.md](docs/github-setup.md), 문서별 미결·확정 현황은 [docs/README.md](docs/README.md#미결-사항)를 본다.
