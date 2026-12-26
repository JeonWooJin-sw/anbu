/* 자동 생성 — .github/dashboard/build_data.py. 직접 고치지 않는다. */
window.ANBU_DATA = {
 "generatedAt": "2026-12-26 12:36",
 "ref": "main@d1e17a7",
 "today": null,
 "status": {
  "G19": "doing",
  "G02": "doing",
  "G01": "doing",
  "G20": "doing",
  "G03": "doing",
  "G10": "doing",
  "G11": "doing",
  "G13": "doing",
  "G05": "done",
  "G06": "done",
  "G07": "doing",
  "G15": "doing",
  "G17": "doing",
  "G16": "doing",
  "G04": "done",
  "G09": "done",
  "G14": "doing",
  "G08": "doing",
  "F04": "doing",
  "F06": "doing",
  "F03": "doing",
  "F05": "doing",
  "F01": "done",
  "F02": "done",
  "F08": "doing"
 },
 "handoffs": [
  {
   "from": "BEA",
   "to": "BEB",
   "goal": null,
   "text": "계약 PR(`contract/0-kpi-wrong-result`) 위에 쌓았어요. 계약 PR이 먼저 머지돼야 해요. - 안부 결과 조회(`summary/query/`)를 고쳤어요. 담당 패키지라 리뷰 부탁해요. - @heejudy `ResultPage.tsx` · `guardian.cs…",
   "ref": "#153",
   "days": 11
  },
  {
   "from": "BEA",
   "to": "A",
   "goal": null,
   "text": "@ahyeon24 계약 변경이라 양쪽 리뷰 부탁해요. `questionNo`는 필수 값이에요. - 구현 PR(`feat/0-kpi-measurement`)을 이 브랜치 위에 쌓았어요. 이 PR이 먼저 머지돼야 해요.",
   "ref": "#152",
   "days": 11
  }
 ],
 "stale": [],
 "records": [
  {
   "d": "2026-10-31",
   "t": "02:59",
   "who": "B",
   "kind": "PR",
   "ref": "#3",
   "title": "feat(elder): 한 턴 음성 왕복 PoC — 목 서버 · 클라이언트",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/3",
   "did": "`poc/one-turn/`에 한 턴 음성 왕복 PoC를 만들었다. 명세: docs/features/1-one-turn-audio.md (#2) - 목 서버(Node 20 이상, 표준 라이브러리만 사용, npm install 불필요): 입력 검사 · 같은 turnId 멱등 · 16초 기…",
   "goals": {
    "G19": "done"
   },
   "conns": [
    8
   ],
   "lv": [
    [
     8,
     0,
     1
    ]
   ],
   "ev": "직접 돌린 결과** (Node 24.15 · 22.17 + curl. 테스트 음성은 실행 중에 임시로 만들었고 커밋하지 않았다) | 확인 | 결과 | | --- | --- | | 목 서버 기동 `node poc/on…",
   "diff": "1. 송신 형식이 브라우저 원본(webm/opus · mp4/aac)이다. v4 4.5는 WAV 16kHz다(명세 4절 1번, 중간기획서 4절). 2. 경로가 `/poc/turns`이고 동기 응답이며 인증이 없다(v4 4.3 · 4.4와 다름). 계약 v1이 나오면 `api.js`만 바…"
  },
  {
   "d": "2026-10-31",
   "t": "02:59",
   "who": "B",
   "kind": "PR",
   "ref": "#2",
   "title": "docs(elder): 한 턴 음성 왕복 API 명세",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/2",
   "did": "한 턴 음성 왕복 PoC의 API 명세를 기능 노트로 썼다: [docs/features/1-one-turn-audio.md](docs/features/1-one-turn-audio.md) `POST /poc/turns`(multipart: audio + meta), 송신 webm/opu…",
   "goals": {
    "G19": "doing"
   },
   "conns": [
    8
   ],
   "ev": "문서 PR이라 실행할 코드는 없다. - 명세의 예시 JSON 4개(요청 meta · 응답 · 오류 모양 · 오류 예시)를 JSON 파서로 검사해 모두 통과했다. - curl 예시 · 크롬 · 사파리 실제 호출은 다음…",
   "diff": "1. 송신 형식이 브라우저 원본(webm/opus, mp4/aac)이다. v4 4.5는 WAV 16kHz다. 중간기획서 4절(9주차 회의)이 \"서버가 둘 다 받거나 변환\" 전제를 정했다. 계약 v1에서 다시 정한다. 2. 경로가 `/poc/turns`이고 동기 응답이며 callId · …"
  },
  {
   "d": "2026-11-02",
   "t": "09:14",
   "who": "BEA",
   "kind": "PR",
   "ref": "#5",
   "title": "chore(docs): BE-A GitHub 아이디 등록 (@Kangminseong1)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/5",
   "did": "BE-A GitHub 아이디(@Kangminseong1)를 README 역할표, `.github/CODEOWNERS`, `dashboard/team.json`에 등록했다. CODEOWNERS는 담당자가 나 혼자인 `/evaluation/` 줄만 주석을 풀었다. 여러 명이 같이 쓰는 줄(…",
   "ev": "`git diff main` — 3개 파일, 7줄 변경 - `dashboard/team.json`은 유효한 JSON이다(`node -e \"require('./dashboard/team.json')\"`) - 머지 후 …"
  },
  {
   "d": "2026-11-18",
   "t": "16:49",
   "who": "BEA",
   "kind": "PR",
   "ref": "#12",
   "title": "contract: 공용 열거값을 03-spec 기준으로 정리하고 openapi.yaml 초안 추가",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/12",
   "did": "`common-enums.schema.json`을 03-spec §1.3 기준으로 정리 (지병 3종, 카테고리 8종 등) - 03-spec §1~§8의 API 16종을 `openapi.yaml`(OpenAPI 3.1)로 옮김 - 열거값은 `common-enums.schema.json`을…",
   "goals": {
    "G02": "doing"
   },
   "conns": [
    1,
    2,
    3,
    4,
    5,
    6,
    7,
    8,
    9,
    10
   ],
   "handoff": {
    "to": "BEB",
    "text": "A·백엔드: 경로·필드는 이 파일 기준으로 맞춤. 백엔드가 준비되기 전에는 이 파일로 목 서버를 띄워 사용 - 보호자 설정 백엔드(#6)의 경로·필드를 이 계약에 맞춰 줄여 주세요 (미결 Q-02)"
   },
   "ev": "API 16종, 내부 `$ref` 전부 연결 확인 (스크립트) - YAML 파서로는 검증 못 함. 리뷰 때 Swagger Editor 등으로 열어서 확인 필요",
   "diff": "설정을 저장하기 전 `callTime`을 `null`로 둠 (명세에 없던 부분, 미결 Q-28과 함께 확인) - 오류 코드는 명세에 있는 5개만 넣음. 나머지는 미결 Q-22"
  },
  {
   "d": "2026-11-18",
   "t": "16:50",
   "who": "BEA",
   "kind": "PR",
   "ref": "#13",
   "title": "Docs/12 update docs",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/13",
   "did": "옛 문서(v4·중간 기획서·결정 기록·옛 그림·보고서) 삭제, 01~04 네 문서로 정리 - `docs/README.md`(색인·미결 표), `open-judgment-values.md`, `user-test-plan.md`, `assets/` 추가 - 1주차 ① 정상 흐름(11/22)…",
   "handoff": {
    "to": "BEB",
    "text": "전원: 1주차 목표는 04 §3.2 \"1주차 목표\" 확인 - 미결 Q-02(보호자 설정 백엔드 기준) 확인 부탁드립니다 - 계약 PR(`contract/12-openapi-v1`) 먼저 머지 필요 (`openapi.yaml` 링크)"
   },
   "diff": "없음 (이 PR이 기준 문서)"
  },
  {
   "d": "2026-11-18",
   "t": "17:14",
   "who": "BEA",
   "kind": "PR",
   "ref": "#14",
   "title": "Chore/12 collab settings",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/14",
   "did": "README·CONTRIBUTING·AGENTS: 새 역할(A 프론트, B 인프라, BE-A/BE-B), 01~04 문서 기준 반영 - `.github`: 이슈·PR 템플릿, PR 도우미 규칙, CODEOWNERS(BE-B 아이디) 갱신 - 마일스톤을 1주차(11/25)~4주차(12/1…",
   "ev": "`bash -n scripts/setup-github.sh` 통과 (실행은 안 함) - 마크다운 링크·앵커 검사: 문제 0건"
  },
  {
   "d": "2026-11-18",
   "t": "20:54",
   "who": "BEA",
   "kind": "PR",
   "ref": "#16",
   "title": "Feat/6 backend skeleton",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/16",
   "did": "기존 뼈대(`feat/6-be-skeleton`)의 Gradle, Clock, 공통 오류 처리, 테스트 구성 재사용 - API 경로를 `/api/v1`에서 `/api`로 변경 - 옛 테이블 마이그레이션, 보호자 코드, 테스트 보호자 프로필 삭제 - 오류 코드를 `ErrorCode` en…",
   "goals": {
    "G01": "doing"
   },
   "conns": [
    11,
    12
   ],
   "handoff": {
    "to": "BEB",
    "text": "`feat/6-elder-settings`, `feat/6-question-config`를 이 뼈대 위로 옮기고 명세에 맞게 줄여 주세요 (미결 Q-02) - 인프라: 접속 정보는 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`로 전달. ALB 상태 확인은 `/ap…"
   },
   "ev": "JDK 21 컨테이너에서 `./gradlew test bootJar` 성공 (테스트 4개 통과) - `docker build` 성공, PostgreSQL과 함께 실행 시 `/api/actuator/health` 20…",
   "diff": "404·405·500은 공통 오류 형식이 아닌 Spring 기본 형식으로 응답 (`requestId` 없음) - 뼈대 정리 담당을 BE-B에서 BE-A로 변경 (두 담당 합의)"
  },
  {
   "d": "2026-11-18",
   "t": "20:54",
   "who": "BEA",
   "kind": "PR",
   "ref": "#15",
   "title": "Contract/12 openapi v1",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/15",
   "did": "요청 본문이 있는 API 8개에 `400 VALIDATION_FAILED` 응답 추가 - 오류 코드 설명을 6개 기준으로 수정 - `Question.no` 필드를 YAML이 `false`로 읽던 버그 수정",
   "goals": {
    "G02": "doing"
   },
   "conns": [
    1,
    2,
    4,
    5,
    7,
    8
   ],
   "ev": "`openapi-spec-validator` 통과 - API 16개 유지, 요청 본문이 있는 API 8개 모두 400 응답 확인",
   "diff": "없음 (`VALIDATION_FAILED`의 03 §1.2 반영은 백엔드 뼈대 PR에 포함)"
  },
  {
   "d": "2026-11-19",
   "t": "23:31",
   "who": "BEA",
   "kind": "PR",
   "ref": "#19",
   "title": "docs: 1주차 완료 기준을 로컬 검증으로 변경, 일정은 04에서만 관리",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/19",
   "did": "04: 11/22 완료 기준을 로컬(Docker Compose + Vite)과 안드로이드 폰 검증으로 변경 - 04: 배포 환경 연결을 11/24 완료 기준으로 이동 - 04: \"구현 세부 규칙은 담당자가 정하고 공유\" 원칙과 로컬 검증 방법 추가 - README·연결점 문서에서 일정 …",
   "ev": "수정한 문서의 링크·앵커 검사: 문제 0건",
   "diff": "없음 (이 PR이 수행 계획을 고침)"
  },
  {
   "d": "2026-11-21",
   "t": "19:08",
   "who": "BEA",
   "kind": "PR",
   "ref": "#18",
   "title": "feat(backend): 담당자별 모듈 패키지 분리와 모듈 경계 검사",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/18",
   "did": "02-design §5 모듈을 패키지로 분리 - BE-B: `account`, `schedule`, `summary.query` - BE-A: `dialog`, `question`, `analysis`, `summary.generation`, `aiadapter` - 공통: `commo…",
   "goals": {
    "G01": "doing"
   },
   "handoff": {
    "to": "BEB",
    "text": "PR #17을 이 구조로 옮겨 주세요 - `elder`, `guardian` → `account` 아래로 이동 - `ElderDirectory`, `CurrentElder`, `Disease` → `account.api`로 이동 - 마이그레이션 → `db/migration/account…"
   },
   "ev": "JDK 21에서 `./gradlew test bootJar` 통과 (6개) - 다른 모듈의 내부 클래스를 직접 쓰는 코드를 넣으면 테스트 실패 확인 - `db/migration/dialog/`의 마이그레이션 적용 확…"
  },
  {
   "d": "2026-11-21",
   "t": "21:26",
   "who": "BEA",
   "kind": "결정",
   "ref": "#26",
   "title": "백엔드 공용 계약 상수는 생성해서 커밋",
   "url": "https://github.com/JeonWooJin-sw/anbu/issues/26",
   "did": "백엔드는 `packages/contracts/schemas/common-enums.schema.json`의 열거값 8종을 Java enum으로 **생성해서 커밋**한다. - 위치: `backend/src/main/generated/java/com/anbu/common/contract/`…"
  },
  {
   "d": "2026-11-21",
   "t": "22:55",
   "who": "A",
   "kind": "PR",
   "ref": "#20",
   "title": "chore: 프론트 두 앱 뼈대 · pnpm workspace · Vite proxy · UI 토큰",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/20",
   "did": "pnpm workspace + `apps/guardian-pwa`(5173, /guardian/) · `apps/elder-pwa`(5174, /elder/) 뼈대 (React 19, Vite 8, 보호자 앱은 react-router 7) - 두 앱 모두 Vite에서 `/api` → `…",
   "goals": {
    "G20": "doing",
    "G01": "doing"
   },
   "ev": "`pnpm check`, `pnpm build` 통과 - localhost:5173/guardian/, localhost:5174/elder/ 열림, 보호자 화면 이동 확인 - `/api/guardian/login`…",
   "diff": "없음 - 참고: 변경 1225줄 중 863줄은 자동 생성된 `pnpm-lock.yaml`이라 실제 코드는 약 360줄이에요."
  },
  {
   "d": "2026-11-22",
   "t": "14:01",
   "who": "BEA",
   "kind": "결정",
   "ref": "#38",
   "title": "BE-A ↔ BE-B 모듈 접점 — 세션 열기 · 설정 조회 · 판정 · 대화 기록 쓰기",
   "url": "https://github.com/JeonWooJin-sw/anbu/issues/38",
   "did": "원칙** - 다른 모듈 호출은 `api` 패키지로만 - 테이블 하나에 쓰는 모듈 하나. 대화 테이블(`sessions` · `session_questions` · `answers`)과 녹음 · 질문 음성 파일은 음성 대화만 씀 - 질문 생성 · 대화 분석 · 판정은 결과를 돌려주고, 음…"
  },
  {
   "d": "2026-11-22",
   "t": "16:52",
   "who": "A",
   "kind": "PR",
   "ref": "#31",
   "title": "feat: 계약 기반 API 클라이언트 · 타입 생성 · Prism 목 서버",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/31",
   "did": "두 앱에 계약(openapi.yaml) 기반 API 호출 코드: 보호자(가입 · 로그인 · 고령자 등록 · 고령자 목록 · 설정 · 지금 안부 · 결과 조회), 고령자(기기 연결 · 현재 세션 · 통화 시작 · 대답 제출 · 종료) - `pnpm gen:api`: 계약에서 TypeScr…",
   "goals": {
    "G20": "doing"
   },
   "handoff": {
    "to": "B",
    "text": "루트 package.json에 명령(gen:api, mock)과 개발 도구(Prism, openapi-typescript, 생성 전용 TypeScript 5)를 추가했습니다. 확인 부탁드려요. - 백엔드 API가 들어오면 프론트는 목 서버만 끄면 바로 붙어요."
   },
   "ev": "`pnpm gen:api`, `pnpm check` 통과. 계약에 없는 값(예: consent: false, next: 'NOPE')은 타입 오류로 막히는 것 확인 - `pnpm mock` + Vite 경유 요청: …",
   "diff": "없음 - 참고: schema.d.ts · enums.ts(2,260줄)와 pnpm-lock.yaml은 자동 생성이에요. 고령자 앱의 http.ts · storage.ts · gen-api.mjs는 보호자 앱과 똑같은 복사본이라 코드의 양이 많아졌습니다. - 참고: 생성 도구(openap…"
  },
  {
   "d": "2026-11-22",
   "t": "22:22",
   "who": "B",
   "kind": "PR",
   "ref": "#43",
   "title": "chore(docs): B GitHub 아이디 등록 (@JeonWooJin-sw)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/43",
   "did": "B GitHub 아이디(@JeonWooJin-sw)를 README 역할 표, `.github/CODEOWNERS`, `dashboard/team.json`에 등록했다. CODEOWNERS는 B 혼자 맡은 줄(`/infra/local/`, `/infra/aws/`, `/scripts/`,…",
   "handoff": {
    "to": "A",
    "text": "A 자리만 남았어요. 같은 방식으로 README · CODEOWNERS · team.json의 A 칸을 채우고, 공동 줄(`*`, `/packages/contracts/`)은 마지막 자리라 `#`까지 지워 주시면 돼요. - 머지 후 `infra/`, `scripts/`, `.github…"
   },
   "ev": "`git diff main` — 3개 파일, 8줄 변경. 다른 사람 자리는 그대로 - `node -e \"require('./dashboard/team.json')\"` → 유효한 JSON - GitHub CODEOWN…"
  },
  {
   "d": "2026-11-22",
   "t": "22:22",
   "who": "B",
   "kind": "PR",
   "ref": "#29",
   "title": "chore(infra): 로컬 전체 기동 compose · .env.example · 안내",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/29",
   "did": "`infra/local/docker-compose.yml`: PostgreSQL 17 + 백엔드(`backend/Dockerfile`, AWS와 같은 이미지). `docker compose up -d --build --wait` 한 번으로 백엔드 상태 확인(`/api/actuator/h…",
   "goals": {
    "G01": "doing"
   },
   "conns": [
    11
   ],
   "handoff": {
    "to": "BEA",
    "text": "① STT·LLM(Gemini) 키 변수 이름이 정해지면 알려 주세요. `.env.example`과 compose에 추가할게요. ② 녹음·질문 음성 로컬 저장 경로도 알려 주세요. 컨테이너는 root가 아닌 `anbu` 사용자로 돌고 `/app`은 root 소유라, 그 경로에 쓰려면 볼…"
   },
   "ev": "처음 상태에서 `cd infra/local && docker compose up -d --build --wait` → postgres · backend 둘 다 healthy, `curl localhost:8080/a…",
   "diff": "없음. 참고: `infra/README.md`의 \"폰 테스트용 HTTPS 안내\"를 USB + `adb reverse` 안내로 고쳤어요(`localhost`는 보안 출처라 HTTPS 없이 마이크가 동작, 11/22 목표 문서 기준)"
  },
  {
   "d": "2026-11-22",
   "t": "23:02",
   "who": "BEA",
   "kind": "PR",
   "ref": "#39",
   "title": "docs: 모듈 접점 결정과 데이터 모델 키 정리",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/39",
   "did": "결정 #38(BE-A ↔ BE-B 모듈 접점)을 02-design · 03-spec에 반영 - 대화 테이블은 음성 대화만 씀. 질문 생성 · 대화 분석 · 판정은 결과를 돌려줌 - 03 §3.1 `resolveElder` 추가, `getElderSettings` 입력을 고령자 ID로 -…",
   "goals": {
    "G03": "doing",
    "G10": "doing"
   },
   "conns": [
    6,
    9
   ],
   "handoff": {
    "to": "BEB",
    "text": "결정 #38의 BE-B 몫: `account.api`(`resolveElder` · `getElderSettings`), `schedule.api`(`judge`), 재알림 · 미루기 시각을 둘 일정·알림 쪽 테이블, 요약 조회는 대화 기록을 음성 대화 api로 읽기. §5.3 \"BE-…"
   },
   "ev": "문서만 변경. GitHub 미리보기에서 02 §5.3 표와 관계도, 03 §3.1 · §4.1 · §5.1 표 확인",
   "diff": "이 PR이 기획서를 고침 (결정 #38). 설정 조회 입력을 기기 토큰 → 고령자 ID, `judge`는 판정 결과를 저장하지 않고 반환, 재알림 · 미루기 시각을 `sessions`에서 일정·알림 쪽으로 이동"
  },
  {
   "d": "2026-11-22",
   "t": "23:02",
   "who": "BEA",
   "kind": "PR",
   "ref": "#30",
   "title": "feat(be-data): 백엔드 공용 계약 상수 생성·검증",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/30",
   "did": "`packages/contracts/schemas/common-enums.schema.json`의 열거값 8종을 Java enum으로 생성해 `backend/src/main/generated/java/com/anbu/common/contract/`에 커밋했다. `./gradlew gen…",
   "goals": {
    "G02": "doing"
   },
   "ev": "`cd backend && ./gradlew test` — `verifyContractEnums` 통과, 전체 통과",
   "diff": "없음. 결정 내용은 #26에 기록했다."
  },
  {
   "d": "2026-11-22",
   "t": "23:03",
   "who": "BEA",
   "kind": "PR",
   "ref": "#40",
   "title": "feat(be-call): AI 어댑터 STT·TTS 인터페이스와 Fake 구현",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/40",
   "did": "AI 어댑터의 `SttProvider`·`TtsProvider` 인터페이스, 결과 타입 `AnswerAnalysis`(`answer`는 생성된 계약 상수 `com.anbu.common.contract.AnswerClassification`), `AiUnavailableException`…",
   "goals": {
    "G11": "doing",
    "G13": "doing"
   },
   "conns": [
    7,
    8
   ],
   "ev": "`cd backend && ./gradlew test` — `FakeProvidersTest` 2개(기본값 Fake, 다른 값이면 Fake 빠짐) 포함 전체 통과",
   "diff": "없음. 공용 계약 상수(#26) 위에 쌓아, 손으로 옮긴 사본 없이 생성된 `AnswerClassification`을 쓴다."
  },
  {
   "d": "2026-11-22",
   "t": "23:05",
   "who": "BEA",
   "kind": "PR",
   "ref": "#41",
   "title": "feat(be-call): Chirp 3 HD TTS 실제 구현과 하루 호출 한도",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/41",
   "did": "`ChirpTtsProvider`(Google TTS REST, `anbu.ai.provider=google`)와 `AiCallLimiter`(모든 서버 합산 하루 호출 한도, DB `ai_call_counts`)를 추가했다. 설정은 `anbu.ai.google.tts.*`. 이 PR은…",
   "goals": {
    "G11": "doing"
   },
   "conns": [
    7
   ],
   "ev": "`./gradlew test` 16개 통과 (`ChirpTtsProviderTest` 5, `AiCallLimiterTest` 3 — 실제 PostgreSQL). 실제 API 확인: mp3 크기 0.5=25,536B…",
   "diff": "없음. 문서상 `미정`이던 TTS 시간 제한을 5초로, 호출 한도를 \"하루 총 호출 수(값 비움)\"로 정하고 Q-13에 기록했다."
  },
  {
   "d": "2026-11-22",
   "t": "23:08",
   "who": "BEB",
   "kind": "PR",
   "ref": "#10",
   "title": "chore(docs): BE-B GitHub 아이디 등록 (@ahyeon24)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/10",
   "did": "BE-B GitHub 아이디(@ahyeon24)를 README 역할표, `.github/CODEOWNERS`, `dashboard/team.json`에 등록했다. CODEOWNERS는 BE-A · BE-B 두 자리가 모두 채워진 `/backend/` · `/packages/catalog…",
   "handoff": {
    "to": "BEA",
    "text": "이제 `backend/` · `packages/catalog/`를 고치는 PR은 민성님과 저 둘이 자동으로 리뷰어가 됩니다. - A · B: 같은 방식으로 자기 자리를 채우고, 공동 줄의 마지막 자리를 채우는 사람이 `#`을 지워 주세요."
   },
   "ev": "3개 파일, 6줄 변경 - `dashboard/team.json`은 유효한 JSON이다(`node -e \"require('./dashboard/team.json')\"`) - @ahyeon24는 레포 쓰기 권한이 있어…"
  },
  {
   "d": "2026-11-23",
   "t": "00:19",
   "who": "A",
   "kind": "PR",
   "ref": "#34",
   "title": "feat: 공용 UI — Button · Icon 컴포넌트",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/34",
   "did": "`packages/ui`에 두 앱이 같이 쓰는 Button · ButtonLink · Icon 추가 (수치는 화면 목업 그대로) - Button: size `lg`(고령자 90px) · `md`(보호자 56px), variant 초록 · 회색 · 빨강 · 회색+빨간 글자 · 글자만, 아…",
   "goals": {
    "G20": "doing"
   },
   "ev": "`pnpm check` (packages/ui · 두 앱) 통과 - 보호자 앱에서 `@anbu/ui`를 가져와 빌드 → 버튼 스타일이 번들에 들어가는 것 확인 - 고령자 통화 화면(다음 PR)에서 실제 사용 확인",
   "diff": "없음 - 참고: icon-paths.ts(49줄)는 아이콘 모양 데이터예요."
  },
  {
   "d": "2026-11-23",
   "t": "00:53",
   "who": "A",
   "kind": "PR",
   "ref": "#48",
   "title": "chore(docs): A GitHub 아이디 등록 (@heejudy)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/48",
   "did": "A GitHub 아이디(@heejudy)를 README 역할 표, `.github/CODEOWNERS`, `dashboard/team.json`에 등록했다. CODEOWNERS는 A 혼자 맡은 줄(`/apps/elder-pwa/`, `/apps/guardian-pwa/`, `/packa…",
   "ev": "`git diff main` — 3개 파일, 7줄 변경. 다른 사람 자리는 그대로 - `node -e \"require('./dashboard/team.json')\"` → 유효한 JSON - GitHub CODEOWN…"
  },
  {
   "d": "2026-11-23",
   "t": "19:32",
   "who": "BEA",
   "kind": "PR",
   "ref": "#65",
   "title": "fix(infra): 로컬 compose 백엔드 상태 확인 404 해결",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/65",
   "did": "`application.yml`에 `management.endpoint.health.probes.enabled: true` 추가 → `/api/actuator/health/liveness` · `readiness`가 열림 - `infra/local/docker-compose.yml`의 …",
   "goals": {
    "G01": "doing"
   },
   "conns": [
    11
   ],
   "ev": "`cd infra/local && docker compose up --build --wait -d` → backend `Up (healthy)`, postgres `Up (healthy)` - `curl localh…",
   "diff": "없음. 녹음 업로드 크기는 기본값(1MB)을 그대로 둠 — 대답이 짧은 대화라 충분하다고 판단"
  },
  {
   "d": "2026-11-23",
   "t": "19:32",
   "who": "BEA",
   "kind": "PR",
   "ref": "#67",
   "title": "contract: 질문 음성 설명 문법 오류와 오류 상세 타입",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/67",
   "did": "`openapi.yaml` 652행 `Question.audio`의 `description: 질문 음성 (mp3, Base64)` — 따옴표 없는 쉼표가 flow mapping을 끊어 `Base64)`가 별도 키로 읽혔음 → 따옴표로 감쌈 - `Error.error.details`에 `…",
   "goals": {
    "G02": "doing"
   },
   "conns": [
    7,
    8
   ],
   "ev": "`pnpm gen:api` → 생성 타입 diff: 질문 음성 설명 `(mp3` → `(mp3, Base64)`, `details: Record<string, never>` → `{ [key: string]: unk…",
   "diff": "없음 (계약 의미는 그대로, 문법 · 타입만 고침)"
  },
  {
   "d": "2026-11-23",
   "t": "19:34",
   "who": "BEB",
   "kind": "PR",
   "ref": "#17",
   "title": "feat(be-b): 계정 관리 — 고령자 등록 · 안부 설정 · 기기 연결 API",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/17",
   "did": "README 미결 Q-02 합의안대로 #8 · #9를 03-spec 기준으로 다시 만들고, 최신 `main`(모듈 패키지 · `ErrorCode`) 위로 옮겼습니다. - API: `POST /api/guardian/elders`, `GET · PUT /api/guardian/elders…",
   "goals": {
    "G03": "doing",
    "G05": "done",
    "G06": "done",
    "G07": "doing"
   },
   "conns": [
    1,
    2,
    3,
    4
   ],
   "handoff": {
    "to": "BEA",
    "text": "고령자 API 인증은 `AccountApi.resolveElder(토큰)`, 세션 열 때 설정은 `AccountApi.getElderSettings(elderId)`로 가져가시면 됩니다. `sessions.elder_id` FK는 이 PR 머지 뒤 추가 가능 - @JeonWooJin-s…"
   },
   "ev": "`cd backend && ./gradlew test` → 전체 29개 통과 (`ModuleBoundaryTest` 포함, Testcontainers PostgreSQL 17) - `ElderAccountApiTes…",
   "diff": "명세에 없어서 정한 값: 이름 40자, 직접 질문 100자, 약 이름 40자 · 최대 10개 - 시도 제한은 서버 메모리라 이중화 시 서버마다 따로 셈. CloudFront 뒤 실제 IP 처리는 별도 PR"
  },
  {
   "d": "2026-11-23",
   "t": "19:34",
   "who": "BEB",
   "kind": "PR",
   "ref": "#69",
   "title": "feat(be-b): 질문별 · 세션 판정 judge",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/69",
   "did": "`schedule.api.JudgeApi.judge(JudgeRequest) → Judgement` — #38에서 정한 입출력 그대로 - 입력: 세션 ID · 고령자 ID · 날짜(Asia/Seoul) · 세션 상태, 질문별 `no` · `category` · `disease` · `a…",
   "goals": {
    "G15": "doing"
   },
   "conns": [
    9
   ],
   "handoff": {
    "to": "BEA",
    "text": "위험 발언 즉시와 통화 종료 때 `JudgeApi.judge(...)`를 부르고 결과를 `session_questions.result` · `sessions.result`에 저장하시면 됩니다 - @Kangminseong1 `packages/catalog/rules.yaml` 리뷰 부탁드…"
   },
   "ev": "`cd backend && ./gradlew test` 통과 (`ModuleBoundaryTest`, `verifyCatalog` 포함). 복사본을 일부러 바꾸면 `verifyCatalog`가 실패하는 것 확인 - …",
   "diff": "명세에 없어서 정한 것: \"절반 이상\"은 정확히 절반 포함, 하나도 안 답한 `PARTIAL`은 세션 판정 `null` - `rules.yaml`의 R-22 알림 문구는 임시 (명세에 문구 없음)"
  },
  {
   "d": "2026-11-23",
   "t": "19:34",
   "who": "BEB",
   "kind": "PR",
   "ref": "#71",
   "title": "feat(be-b): dialog.api 인터페이스 초안 — 세션 열기 · 상태 · 미응답 · 대화 기록 조회",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/71",
   "did": "11/23 카톡에서 BE-A 동의를 받고, BE-B가 `dialog.api` 인터페이스 초안을 올립니다. 구현은 없습니다. ring-now · 재알림 · 누적 알림 · 결과 조회가 이 모양에 맞춰 붙습니다. | 메서드 | 입력 → 출력 | 쓰는 곳 | 근거 | |---|---|---|-…",
   "goals": {
    "G10": "doing"
   },
   "conns": [
    6
   ],
   "handoff": {
    "to": "BEA",
    "text": "메서드 이름 · 입출력이 구현 계획과 맞는지 봐 주세요. 바꾸셔도 됩니다 - 다음: `openSession`은 세션 행을 `WAITING`으로 만드는 데까지만 제가 구현하고(질문 준비는 TODO로 남김) ring-now를 붙이려 합니다. #52 위에 쌓습니다"
   },
   "ev": "컴파일, `ModuleBoundaryTest` · `AnbuApplicationTests` 로컬 통과 (구현 bean이 없어도 기동됨)",
   "diff": "`getLastSessionOn`은 03 §5.1에 없음. 결과 조회(03 §8.1 `getCheckResult`)가 대화 기록을 `dialog.api`로 읽어야 해서 추가 (#38)"
  },
  {
   "d": "2026-11-23",
   "t": "19:34",
   "who": "BEA",
   "kind": "PR",
   "ref": "#52",
   "title": "feat(be-call): 대화 테이블 세션·질문·대답 기록",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/52",
   "did": "`db/migration/dialog/V20261122_1__create_dialog_tables.sql` — 음성 대화가 쓰는 `sessions` · `session_questions` · `answers` 테이블을 02-design §5.3대로 만든다. - `sessions`: `(…",
   "goals": {
    "G03": "doing"
   },
   "conns": [
    6,
    7,
    8
   ],
   "ev": "`./gradlew test --rerun` 16개 통과. Testcontainers PostgreSQL에 Flyway가 `20261121.1`(ai_call_counts) · `20261122.1`(dialog t…"
  },
  {
   "d": "2026-11-23",
   "t": "19:35",
   "who": "B",
   "kind": "PR",
   "ref": "#45",
   "title": "infra(aws): 축소 구성 기록과 운영 명령",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/45",
   "did": "서울 리전에 축소 구성을 만들었다: 예산 알림, VPC · 서브넷 4 · 보안 그룹 3, RDS PostgreSQL 17(Single-AZ, 프라이빗), S3 2(화면용 · 녹음용), ECR, EC2 `t4g.small` + ALB, CloudFront + CloudFront Funct…",
   "goals": {
    "G17": "doing"
   },
   "conns": [
    12
   ],
   "handoff": {
    "to": "BEA",
    "text": "@ahyeon24 배포 서버는 `DB_URL` · `DB_USERNAME` · `DB_PASSWORD`를 SSM에서 받아 컨테이너에 넘겨요. 새 환경 변수가 필요하면 알려 주세요(`run.sh`에 추가). `/api` 응답 대기는 60초예요 - @heejudy 11/24에 두 앱 빌드를…"
   },
   "ev": "`curl https://di2bi4j8aj2b.cloudfront.net/api/actuator/health/liveness` → `{\"status\":\"UP\"}` 200 - http → https 301, 없는 A…",
   "diff": "없음 (02-design §4 축소 구성 그대로, 일반 AWS 계정 · 서울) - 명세에 없어서 정한 값: EC2 `t4g.small`(arm64), RDS `db.t4g.micro`, ALB 상태 확인 `/api/actuator/health/liveness` 15초 · 정상 2회 · …"
  },
  {
   "d": "2026-11-23",
   "t": "19:36",
   "who": "A",
   "kind": "PR",
   "ref": "#49",
   "title": "feat(elder): 녹음 · 재생 · 통화 흐름 · 통화 목 서버",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/49",
   "did": "`call/audio.ts`: poc/one-turn의 녹음 · 재생을 TypeScript로 옮김. 질문 음성은 서버가 주는 Base64 mp3로 재생, 녹음은 audio/webm. 마이크는 녹음하는 동안에만 켜고 오류가 나도 반드시 끔 - `call/flow.ts`: 통화 시작 → […",
   "goals": {
    "G20": "doing"
   },
   "conns": [
    7,
    8
   ],
   "handoff": {
    "to": "BEA",
    "text": "03-spec §5대로 부르고 있어요. 대답 제출은 multipart(questionNo · attempt · audio=answer.webm)예요. 실제 API가 생기면 목 서버만 끄면 붙어요. - 화면은 다음 PR(통화 화면)에서 이 흐름을 써요."
   },
   "ev": "`pnpm check` 통과 (이 브랜치 단독으로도 통과 확인) - 통화 목 서버에 직접 요청: 토큰 없음 401 · 시작 → 1번 → 2번 RETRY → 2번(attempt 2) → 3번 503 → 재시도 END …",
   "diff": "없음 - 참고: 계약이 audio/webm만 받아서 PoC의 사파리용 mp4 녹음은 뺐어요. - 참고: mock-call.mjs의 localhost는 개발용 목 서버가 요청 경로를 읽는 데만 써요. 앱 코드는 /api 상대 경로만 써요."
  },
  {
   "d": "2026-11-23",
   "t": "19:37",
   "who": "A",
   "kind": "PR",
   "ref": "#54",
   "title": "feat(guardian): 보호자 기본 컴포넌트 — 입력칸 · 체크 · 맨 위 줄 · 로고",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/54",
   "did": "보호자 앱 전용 컴포넌트: TextField(이름표 + 회색 입력칸, 비밀번호 보기), CheckRow(초록 네모 체크), TopBar(뒤로 · 제목 · 오른쪽 글자), Logo - `guardian.css`: 보호자 화면 공통 스타일 (목업 보호자 앱 v2 수치) - 두 앱이 같이 쓰…",
   "goals": {
    "G20": "doing"
   },
   "handoff": {
    "to": "BEB",
    "text": "화면 PR이 6개 더 이어져요(로그인 → 설정 → 홈 → 안부 상세). 이 PR은 컴포넌트뿐이라 계약과 관련된 부분은 없어요."
   },
   "ev": "`pnpm check` 통과 (이 브랜치 단독으로도 통과) - 다음 PR들의 화면에서 실제 사용 확인 (Prism 목 서버)"
  },
  {
   "d": "2026-11-23",
   "t": "19:48",
   "who": "BEA",
   "kind": "PR",
   "ref": "#47",
   "title": "feat(be-call): Gemini STT 전사·분류 구현과 분류 프롬프트",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/47",
   "did": "`GeminiSttProvider`를 추가했다. `gemini-3.5-flash-lite` 1회 호출로 대답 녹음을 전사·분류하고(`responseSchema`로 형식 강제), 결과는 `transcript` · `answer` · `risk`다. 분류 프롬프트 원본은 `packages/…",
   "goals": {
    "G13": "doing"
   },
   "conns": [
    8
   ],
   "ev": "`./gradlew test --rerun` 22개 통과 (`GeminiSttProviderTest` 6). 실제 API 확인(11/21, 이번 PR에서 다시 확인하지 않음): S05 `POSITIVE`, S08 `…",
   "diff": "없음. 문서상 `미정`이던 STT 시간 제한을 시도 1회당 5초로 정하고 Q-13에 기록했다. 분류 프롬프트는 최소판이다."
  },
  {
   "d": "2026-11-23",
   "t": "19:51",
   "who": "BEA",
   "kind": "PR",
   "ref": "#53",
   "title": "feat(be-call): 대화 분석 — 대답 녹음 전사·분류",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/53",
   "did": "대화 분석 `analysis.api.AnswerAnalyzer.analyzeAnswer(질문 문장, 녹음 바이트, 형식)`을 추가했다. 녹음 형식을 정리하고(`audio/webm;codecs=opus` → `audio/webm`, 형식이 없으면 계약대로 `audio/webm`) AI 어…",
   "goals": {
    "G13": "doing"
   },
   "conns": [
    8
   ],
   "ev": "`./gradlew test --rerun` 30개 통과 (`AnswerAnalysisServiceTest` 3: 형식 정리 · 형식 없음 · 실패 전달).",
   "diff": "녹음을 S3 위치 대신 받은 바이트 · 형식으로 받는다(다시 읽는 시간을 없애 한 턴 8초 NFR-01 안에). 03 §7에 반영 - 질문 카테고리 입력은 지금 분류 프롬프트가 쓰지 않아 뺐다(J-01 분류 기준 보강 때 추가). 03 §7에 반영 - 저장하지 않고 결과를 반환하고, 음…"
  },
  {
   "d": "2026-11-23",
   "t": "19:51",
   "who": "BEA",
   "kind": "PR",
   "ref": "#51",
   "title": "feat(be-call): Gemini LLM 문장 생성(generateText)과 Fake",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/51",
   "did": "`LlmProvider.generateText(LlmPurpose, prompt)`와 Gemini 구현 `GeminiLlmProvider`, `FakeLlmProvider`를 추가했다. 용도(`QUESTION` · `SUMMARY`)마다 모델과 시간 제한이 다르고(질문 `gemini-3…",
   "goals": {
    "G11": "doing"
   },
   "conns": [
    7,
    9
   ],
   "ev": "`./gradlew test --rerun` 27개 통과 (`GeminiLlmProviderTest` 5, `FakeProvidersTest`에 LLM 포함). 실제 API 응답 시간(11/21, 이번 PR에서 다시…",
   "diff": "03-spec §8.3에서 `미정`이던 용도 인자를 `LlmPurpose`로 정하고 명세에 반영했다. LLM 시간 제한(질문 4초 · 요약 30초, 시도 1회당)을 Q-13에 기록했다."
  },
  {
   "d": "2026-11-23",
   "t": "19:59",
   "who": "BEA",
   "kind": "PR",
   "ref": "#73",
   "title": "feat(be-call): 질문 생성 — 그날 질문 문장과 음성",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/73",
   "did": "`question.api.QuestionGenerator.generateQuestions` — 지병 · 복약 이름 · 직접 질문을 받아 03-spec §2 순서로 그날 질문 목록을 만들고, 직접 질문은 문장 그대로, 나머지는 LLM 1회 호출로 한꺼번에 만든 뒤 질문마다 TTS(0.85…",
   "goals": {
    "G11": "doing"
   },
   "conns": [
    7
   ],
   "ev": "`cd backend && ./gradlew test --rerun` 37개 통과 (`QuestionGenerationServiceTest` — Fake LLM · TTS로 순서 · 직접 질문 · 대체 문장 · 음성…",
   "diff": "문장 · 음성을 저장하지 않고 음성 대화에 돌려줌(결정 #38, 03 §6에 반영). 질문 목록 · 순서는 질문 생성이 정함(02 §6.2에 반영) - 400줄을 넘음(+538/−25, 백엔드 복사본 빼면 약 +496): 서비스 185줄 · 테스트 176줄 · catalog 파일 원본과…"
  },
  {
   "d": "2026-11-23",
   "t": "20:16",
   "who": "BEA",
   "kind": "PR",
   "ref": "#74",
   "title": "feat(be-call): 음성 대화 세션 열기·질문 준비·질문 음성 저장",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/74",
   "did": "`dialog.api.DialogApi`(#71)의 `openSession` · `getSessionStatus` · `markNoAnswer` 구현 (`dialog.session.DialogSessionService`) - 세션 열기: 같은 고령자 · 안부 시각이면 기존 세션 반환 →…",
   "goals": {
    "G10": "doing"
   },
   "conns": [
    6
   ],
   "lv": [
    [
     6,
     0,
     1
    ]
   ],
   "handoff": {
    "to": "BEB",
    "text": "#72의 `dialog.DialogApiImpl` · `DialogSession` · `DialogSessionRepository`(+ `DialogSessionTest`)를 빼 주세요. 이 PR과 같이 들어가면 `DialogApi` 구현이 두 개가 되어 앱이 뜨지 않습니다. 이 PR …"
   },
   "ev": "`cd backend && ./gradlew test --rerun` 65개 통과 (`DialogSessionServiceTest` 7, `QuestionAudioStorageTest` 1, `ModuleBounda…",
   "diff": "없음 (결정 #38대로 대화 테이블은 음성 대화만 씀) - 머지 뒤 할 일(이 PR에서 하지 않음): 임시 빈 설정(`EmptyElderSettingsSource`)을 main의 `AccountApi.getElderSettings`로 교체 — 지금은 기본 질문 6개만 나옴"
  },
  {
   "d": "2026-11-23",
   "t": "20:17",
   "who": "A",
   "kind": "PR",
   "ref": "#50",
   "title": "feat(elder): 통화 화면 — 안부 전화 · 대화 · 종료 · 오류",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/50",
   "did": "앱을 열면 기기 토큰 확인 → 현재 세션 조회 → 대기(E-05) 또는 안부 전화(E-06, 초록 원이 받기 버튼) - 대화(E-07a~e): 준비 중(점 3개) · 질문 재생(스피커) · 듣는 중(마이크 + 소리 막대 + 다 말했어요) · 확인 중(도는 링) · 재질문 문구, 진행 점…",
   "goals": {
    "G20": "doing"
   },
   "conns": [
    7,
    8
   ],
   "handoff": {
    "to": "BEA",
    "text": "현재 세션이 WAITING · IN_PROGRESS면 안부 전화 화면을 보여요. 연결 번호 입력(E-01)은 다음 PR이에요."
   },
   "ev": "`pnpm check` · `vite build` 통과 - 통화 목 서버로 처음부터 끝까지: 받기 → 띵동 → 말씀하세요 → 재질문 → 503 재시도 → 오늘 안부 끝 → 대기 → 다시 확인 - DANGER=1로 위…",
   "diff": "\"딸에게 전화\" → \"보호자에게 전화\": 관계 정보가 데이터에 없어요 - 대기 화면의 \"다음 안부 내일 오전 9:00\": 고령자 앱이 다음 안부 시각을 받을 API가 없어 뺐어요. 대신 푸시가 생기기 전까지 쓸 [다시 확인] 버튼을 뒀어요 - 대화 화면 오른쪽 위 X(중간 종료): 통화…"
  },
  {
   "d": "2026-11-23",
   "t": "20:18",
   "who": "A",
   "kind": "PR",
   "ref": "#55",
   "title": "feat(guardian): 로그인 · 회원가입 · 로그인 필요 화면 보호",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/55",
   "did": "G-01 로그인: 성공하면 토큰 저장 → 등록한 고령자가 있으면 홈, 없으면 설정 1/6. 틀리면(401) \"이메일이나 비밀번호가 맞지 않아요.\" - G-01b 회원가입: 가입 → 바로 로그인 → 설정 1/6 (인증 메일 없음). 비밀번호 8자 이상, 약관 동의해야 버튼이 켜짐 - 이메…",
   "goals": {
    "G20": "doing"
   },
   "conns": [
    1
   ],
   "handoff": {
    "to": "BEB",
    "text": "`POST /api/guardian/signup`(email · password · name), `POST /api/guardian/login`을 03-spec대로 불러요. 이메일 중복 오류 코드가 정해지면(Q-22) 문구를 나눌게요."
   },
   "ev": "`pnpm check` 통과 (이 브랜치 단독으로도 통과) - Prism 목 서버: 가입 → 설정 1/6, 로그인 → 홈, 이메일 형식 · 비밀번호 8자 · 약관 체크 전에는 버튼 비활성",
   "diff": "회원가입에 \"내 이름\" 칸 추가: 목업은 이메일 · 비밀번호만이지만 계약(03-spec)상 `name`이 필수예요 - 약관 [보기] 숨김: 약관 페이지가 아직 없어요"
  },
  {
   "d": "2026-11-23",
   "t": "20:19",
   "who": "A",
   "kind": "PR",
   "ref": "#57",
   "title": "feat(guardian): 설정 1/6 정보 · 2/6 건강(고령자 등록) · 3/6 약",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/57",
   "did": "1/6 정보(G-02): 화면에 보일 이름 · 내 전화번호 (숫자와 -만 9~20자, 백엔드 검증과 같은 규칙) - 2/6 건강(G-03): 병 칩(고혈압 · 당뇨 · 관절염) · 건강 정보 동의 → [다음]에서 고령자 등록(POST /elders) → elderId · 연결 번호 저장…",
   "goals": {
    "G20": "doing"
   },
   "conns": [
    1,
    3
   ],
   "handoff": {
    "to": "BEB",
    "text": "고령자 등록은 #17과 같은 모양(name · guardianPhone · diseases · consent: true)으로 보내요. 2/6 뒤에 바꾼 병 · 번호 · 약은 6/6 설정 저장(다음 PR) 때 같이 보내요."
   },
   "ev": "`pnpm check` 통과 (이 브랜치 단독으로도 통과) - Prism 목 서버: 1/6 번호 형식 안내 · 2/6 등록 → 3/6 · 약 시트 추가/수정/삭제 · 뒤로 가기와 새로고침에도 값 유지",
   "diff": "호칭 · 관계 · 생활 · 메모 · 약 먹는 시간 · '질문에 약 이름 넣기': 계약에 없어서 뺐어요 (#39 데이터 모델에서도 약 시간을 뺐어요) - 병 5종(심장병 등) · \"없음\" 칩: 계약상 병은 3종이고 1개 이상 골라야 등록돼요"
  },
  {
   "d": "2026-11-23",
   "t": "20:19",
   "who": "A",
   "kind": "PR",
   "ref": "#56",
   "title": "feat(guardian): 설정 공통 — 칩 · 바텀시트 · 단계 틀 · 입력값 보관",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/56",
   "did": "`components/choice.tsx`: Chip(알약 칩), Segmented(있어요/없어요), BottomSheet(바깥 · Esc로 닫힘, body에 그려서 시트 안 Enter가 뒤 폼을 제출하지 않음) - `setup/StepLayout.tsx`: 설정 단계 공통 틀 (뒤로 …",
   "goals": {
    "G20": "doing"
   },
   "handoff": {
    "to": "BEB",
    "text": "설정 화면(다음 PR 두 개)이 쓰는 공통 부분이라 계약과 관련된 부분은 없어요."
   },
   "ev": "`pnpm check` 통과 (이 브랜치 단독으로도 통과) - 다음 PR의 설정 화면에서 실제 사용 확인 (Prism 목 서버)"
  },
  {
   "d": "2026-11-23",
   "t": "20:20",
   "who": "A",
   "kind": "PR",
   "ref": "#60",
   "title": "feat(guardian): 안부 상세 — 요약 · 질문별 대답 · 판정",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/60",
   "did": "G-10 안부 상세(`/result/today` 또는 `/result/YYYY-MM-DD`): 날짜 제목, 통화 시각 · 길이, 한 줄 요약(없으면 상태 문구), 세션 판정, AI 요약(있을 때만) - 질문별 대답: 질문 종류 아이콘 · 이름, 판정(색 · 글자), 질문 문장, 대답(비…",
   "goals": {
    "G16": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "BEB",
    "text": "GET .../checks?date=의 answers(category · question · answer · result)와 oneLine · summary(null이면 숨김)로 그려요."
   },
   "ev": "`pnpm check` 통과 (이 브랜치 단독으로도 통과) - Prism 목 서버: /result/today에서 날짜 제목 · 질문별 아이콘 · 판정 · 질문 · 대답 표시, 뒤로 → 홈",
   "diff": "질문별 판정 문구: 목업의 \"드셨어요\", \"재셨어요\" 같은 문구는 데이터에 없어서 판정 4가지 고정 문구(좋아요 · 살펴봐요 · 바로 확인해요 · 확인 필요해요)로 보여요 - \"바로 확인해요\"(DANGER): 목업에 없어서 빨간 글자 + 경고 아이콘으로 '살펴봐요'와 구분했어요 - 녹음…"
  },
  {
   "d": "2026-11-23",
   "t": "20:20",
   "who": "A",
   "kind": "PR",
   "ref": "#59",
   "title": "feat(guardian): 폰 연결 · 홈(오늘 상태 · 지금 보내기)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/59",
   "did": "G-08 폰 연결: 설정 조회의 연결 번호를 크게 표시(482 916), 5초마다 다시 조회해 만료된 번호는 새 번호로 바꾸고 연결됐는지(linked) 확인 → G-08b 준비 끝(다음 안부 시각 · 질문 수) - G-09 홈: 고령자 목록의 오늘 상태로 카드 표시 — 연결 전 [폰 연…",
   "goals": {
    "G20": "doing"
   },
   "conns": [
    3,
    6
   ],
   "handoff": {
    "to": "BEB",
    "text": "홈은 GET /elders의 linked · callTime · todayStatus · todayOneLine으로 그려요. 오늘 세션이 없을 때 todayStatus가 무엇으로 오는지 정해지면 알려 주세요 (지금은 WAITING처럼 '예정'으로 보여요)."
   },
   "ev": "`pnpm check` 통과 (이 브랜치 단독으로도 통과) - Prism 목 서버: 6/6 저장 → 폰 연결 화면, 홈 카드 · [지금 보내기] → 보냈다는 안내, 로그아웃 → 로그인 화면",
   "diff": "QR 코드 · 알림/마이크/동의/시험 통화 체크: 고령자 앱은 번호 입력만 하고, 이 상태는 서버가 알려 주지 않아요 - 이번 주 달력 · 어제 카드 · 아래 탭 · 어르신 바꾸기: 이번 범위 밖이에요 - 홈 오른쪽 위 [로그아웃] 추가: 목업은 설정 탭에 있지만 설정 탭이 범위 밖이라…"
  },
  {
   "d": "2026-11-23",
   "t": "20:20",
   "who": "A",
   "kind": "PR",
   "ref": "#58",
   "title": "feat(guardian): 설정 4/6 안부 시간 · 5/6 질문 구성 · 6/6 확인(설정 저장)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/58",
   "did": "4/6 안부 시간(G-05): 오전/오후 · 시 · 분(10분 단위), 기본 오전 9:00, \"매일 오전 9:00 · 약 n분\" - 5/6 질문 구성(G-07): 기본 6 아이콘, 고른 병의 질문(03-spec §2 문장), 직접 질문 추가 · 수정 · 삭제 시트(최대 5개, 40자, …",
   "goals": {
    "G20": "doing"
   },
   "conns": [
    2
   ],
   "handoff": {
    "to": "BEB",
    "text": "설정 저장은 #17과 같은 모양으로 보내요. 약이 없으면 medications는 []예요. 전체 질문 수는 화면에서 기본 6 + 병 수 + 직접 질문 수로 계산해 보여 줘요."
   },
   "ev": "`pnpm check` 통과 (이 브랜치 단독으로도 통과) - Prism 목 서버: 시간 바꾸면 요약 문구 변경 · 직접 질문 5개 제한 · 체크 전 [시작하기] 비활성 · 저장 → 폰 연결 화면",
   "diff": "설정 저장 시점: 목업 순서대로 6/6 [시작하기]에서 저장해요 (docs/README.md Q-28 제안의 \"5/6 끝 저장\"과 다름) - 하루 2번 안부 · 질문별 대답 형식 · '아니요면 알림': 계약에 없어서 뺐어요 (계약은 하루 1번) - 4/6 안내 문구: \"하루 1~2번, …"
  },
  {
   "d": "2026-11-23",
   "t": "20:21",
   "who": "A",
   "kind": "PR",
   "ref": "#64",
   "title": "feat(elder): 연결 번호 입력 · 번호 다시 넣기, 고령자 화면 기능 노트",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/64",
   "did": "E-01 연결 번호: \"연결 번호 6자리\" 칸 6개, 폰 숫자 키패드, 6자리가 되면 바로 연결(POST /api/elder/link) → 기기 토큰 · 보호자 번호 저장 - 틀린 번호(LINK_CODE_INVALID) · 너무 많이 틀림(TOO_MANY_ATTEMPTS) 문구 구분, …",
   "goals": {
    "G07": "doing"
   },
   "conns": [
    4
   ],
   "handoff": {
    "to": "BEB",
    "text": "기기 연결은 #17과 같은 모양({ code })으로 보내고, 응답의 deviceToken · guardianPhone을 저장해요. - @Kangminseong1 기능 노트에 통화 흐름(#49 · #50)도 정리해 뒀어요."
   },
   "ev": "`pnpm check` · `vite build` 통과 - Prism 목 서버: 토큰 지우고 새로고침 → 연결 번호 화면 → 6자리 입력 → 자동 연결 → 대기/안부 전화 화면, 숫자 외 글자는 안 들어감",
   "diff": "목업의 '2/4'와 뒤로 버튼: 처음 설정 흐름(E-00 · E-02 · E-03 · E-04)의 일부라 이번 범위 밖이에요"
  },
  {
   "d": "2026-11-23",
   "t": "20:30",
   "who": "BEB",
   "kind": "PR",
   "ref": "#70",
   "title": "feat(be-b): 안부 결과 조회 API 뼈대 — 본인 고령자 확인 · 응답 형식",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/70",
   "did": "`GET /api/guardian/elders/{elderId}/checks?date=YYYY-MM-DD` (03 §8.2, openapi `CheckResult`) - 보호자 토큰 필수(401), 남의 고령자는 404, 날짜 형식 오류 · `date` 없음은 400 `VALIDATIO…",
   "goals": {
    "G16": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "BEA",
    "text": "`dialog.api` 만드실 때 결과 조회에 필요한 값입니다: 그날 마지막 세션의 `status` · `result` · `startedAt` · `endedAt`, 질문별 `no` · `category` · 질문 문장 · 대답 전사 · 질문별 판정 (`CheckRecords.java…"
   },
   "ev": "`cd backend && ./gradlew test` → 로컬 36개 통과 (`ModuleBoundaryTest` 포함). GitHub Actions에는 백엔드 테스트가 없어 로컬 결과입니다 - `CheckResu…",
   "diff": "명세에 없어 정한 것 (팀 확인 필요): - 그날 세션이 없을 때 `WAITING` + 빈 목록. 지난 날짜도 같은 응답이라 404로 할지 화면과 맞춰야 함 - 아직 답하지 않은 질문을 `answers`에 넣을지 (`answer`가 필수 문자열) — `dialog.api` 연결 때 정함"
  },
  {
   "d": "2026-11-23",
   "t": "20:30",
   "who": "BEB",
   "kind": "PR",
   "ref": "#68",
   "title": "feat(be-b): 보호자 가입 · 로그인 · accessToken 인증",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/68",
   "did": "#17 위에 쌓은 PR입니다. #17 머지 뒤 base를 `main`으로 바꿉니다. - API: `POST /api/guardian/signup` (201 `guardianId`), `POST /api/guardian/login` (`accessToken`, `guardianId`) —…",
   "goals": {
    "G04": "done"
   },
   "conns": [
    1
   ],
   "handoff": {
    "to": "A",
    "text": "가입 · 로그인 붙이실 때: 이미 가입한 이메일은 400 `VALIDATION_FAILED` + `details.fields.email` 로 와요(Q-22 미정이라 새 코드 안 만듦). 로그인 실패는 이메일 · 비밀번호 구분 없이 401이에요. local 프로필에서 헤더 없이 보내면 지…"
   },
   "ev": "`cd backend && ./gradlew test` → 전체 34개 통과 (`ModuleBoundaryTest` 포함) - `GuardianAuthApiTest`(6): 가입 → 로그인(대소문자 무시) → 받은 …",
   "diff": "03-spec 예시의 `accessToken`은 JWT 모양(`eyJ...`)이지만, 02 §5 \"RDS: 로그인 토큰\"에 맞춰 DB에 저장하는 무작위 토큰으로 함. 앱은 토큰 내용을 읽지 않아 영향 없음 - 이메일 중복은 `VALIDATION_FAILED`(400, `fields.em…"
  },
  {
   "d": "2026-11-23",
   "t": "20:31",
   "who": "BEB",
   "kind": "PR",
   "ref": "#72",
   "title": "feat(be-b): 최소 openSession(WAITING 세션 열기) · 즉시 안부 시작 ring-now",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/72",
   "did": "11/23 카톡에서 BE-A 동의를 받아, `dialog.api`(#71) 중 세션 행만 다루는 부분을 BE-B가 구현했습니다. | 기능 | 입력 → 출력 | 실패 | |---|---|---| | `openSession` | 고령자 ID, 안부 시각, 트리거 → 세션 ID. 새 세션은 …",
   "goals": {
    "G10": "doing"
   },
   "conns": [
    6
   ],
   "handoff": {
    "to": "BEA",
    "text": "`dialog` 폴더 담당이라 봐 주세요. 엔티티는 `sessions`의 열 일부만 매핑했습니다(`result` · `started_at` · `ended_at` 없음). 대화 진행 구현 때 자유롭게 바꾸셔도 됩니다 - 이 PR은 #70 위에 #52 · #71을 merge로 쌓았습니다.…"
   },
   "ev": "로컬 `./gradlew test` 42개 전부 통과 (새로 `DialogSessionTest` 4, `RingNowApiTest` 2) - 참고: GitHub Actions는 백엔드 테스트를 돌리지 않음",
   "diff": "03 §4.2는 ring-now가 웹 푸시도 보낸다고 하지만, 11/22 목표대로 세션만 엶. 푸시는 후속 PR"
  },
  {
   "d": "2026-11-23",
   "t": "20:43",
   "who": "BEA",
   "kind": "PR",
   "ref": "#75",
   "title": "fix(be-call): 세션을 열 때 계정의 고령자 설정으로 질문 구성",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/75",
   "did": "세션을 열 때 `account.api.AccountApi.getElderSettings(elderId)`로 지병 · 복약 이름 · 직접 질문을 받아 질문 생성에 넘김 - 임시 빈 설정(`ElderSettingsSource` · `EmptyElderSettingsSource`) 삭제 — …",
   "goals": {
    "G10": "doing"
   },
   "conns": [
    6
   ],
   "lv": [
    [
     6,
     1,
     2
    ]
   ],
   "ev": "`cd backend && ./gradlew test --rerun` 76개 통과 (`DialogSessionServiceTest`는 계정 대역으로 설정 전달 확인)",
   "diff": "없음 (결정 #38의 I-02)"
  },
  {
   "d": "2026-11-23",
   "t": "20:44",
   "who": "BEA",
   "kind": "PR",
   "ref": "#76",
   "title": "fix(be-call): Fake TTS가 약 1초 무음 mp3를 돌려주게",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/76",
   "did": "`FakeTtsProvider`가 빈 바이트 배열 대신 약 1초 무음 mp3(MPEG-1 Layer III 128kbps 44.1kHz 모노, 무음 프레임 38개, 15,846바이트)를 돌려줌 - 0바이트 질문 음성이 저장되고 `audio: \"\"`로 내려가 브라우저 재생이 실패하던 문제…",
   "goals": {
    "G11": "doing"
   },
   "conns": [
    7
   ],
   "handoff": {
    "to": "A",
    "text": "로컬 Fake 모드에서 질문 음성이 약 1초 무음으로 재생되고 `ended` 이벤트가 옵니다"
   },
   "ev": "`cd backend && ./gradlew test --rerun` 77개 통과 (`FakeProvidersTest`에 무음 mp3 테스트 1개 추가) - 브라우저(크로미움)에서 같은 바이트를 `decodeAudi…"
  },
  {
   "d": "2026-11-24",
   "t": "11:30",
   "who": "BEA",
   "kind": "PR",
   "ref": "#78",
   "title": "feat(be-call): 고령자 음성 대화 API 4종 구현",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/78",
   "did": "고령자 앱이 쓰는 음성 대화 API 4종을 `dialog.turn`에 구현했다: `GET /elder/sessions/current`, `POST .../start`, `POST .../answers`(multipart 녹음), `POST .../end`. 질문 음성 저장(`Questi…",
   "goals": {
    "G13": "doing"
   },
   "conns": [
    7,
    8
   ],
   "ev": "`cd backend && ./gradlew test --rerun` — 86개 통과 (`ElderDialogApiTest` 포함, 11/24)",
   "diff": "없음 (확인한 범위: 03-spec §5 엔드포인트 이름). 변경이 +1292줄로 400줄을 넘는다."
  },
  {
   "d": "2026-11-24",
   "t": "11:30",
   "who": "BEA",
   "kind": "PR",
   "ref": "#77",
   "title": "feat(be-call): 음성 대화 기록 조회(DialogApi) 구현",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/77",
   "did": "다른 모듈이 대화 기록을 읽는 `DialogApi` 조회를 구현했다: 세션 상태, 미응답 기록, 기간별 대답(`getRecentAnswers`), 날짜별 마지막 세션(`getLastSessionOn`). 저장소는 `dialog.record.DialogRecordRepository`.",
   "goals": {
    "G10": "doing"
   },
   "conns": [
    9,
    10
   ],
   "ev": "`cd backend && ./gradlew test --rerun` — 81개 통과 (`DialogRecordTest`, 11/24)"
  },
  {
   "d": "2026-11-24",
   "t": "11:31",
   "who": "BEA",
   "kind": "PR",
   "ref": "#79",
   "title": "feat(be-b): 보호자 고령자 목록 API 및 안부 결과 조회 DialogApi 연결",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/79",
   "did": "보호자 고령자 목록 API(`GET /guardian/elders`)를 보강하고, 안부 결과 조회가 `DialogApi`로 대화 기록을 읽도록 연결했다(`summary.query.DialogCheckRecords`가 임시 `PendingDialogCheckRecords`를 대체). 이 …",
   "goals": {
    "G16": "doing"
   },
   "conns": [
    3,
    10
   ],
   "ev": "`cd backend && ./gradlew test --rerun` — 87개 통과 (`GuardianElderListApiTest`, `DialogCheckResultIntegrationTest`, 11/24)",
   "diff": "없음. BE-B(`account`·`summary`) 폴더 변경을 포함한다 (`backend/`는 두 BE 공동 소유)."
  },
  {
   "d": "2026-11-24",
   "t": "14:35",
   "who": "BEA",
   "kind": "PR",
   "ref": "#80",
   "title": "feat(be-call): 통화 종료 뒤 대화 요약 생성과 결과 조회 연결 (G15)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/80",
   "did": "대화 종료 · 위험 종료 뒤 비동기로 그날 질문·대답 기록을 LLM(`LlmPurpose.SUMMARY`) 1회 호출로 요약해 `summaries`에 저장한다 (I-05, I-09). 실패하면 저장하지 않는다. - 요약 모듈 공개 타입 `SummaryApi` · `Summary`는 `s…",
   "goals": {
    "G15": "doing"
   },
   "conns": [
    9,
    10
   ],
   "handoff": {
    "to": "BEB",
    "text": "`summary/query/DialogCheckRecords.java`(BE-B 담당)를 고쳐 요약을 읽게 했어요. 리뷰 부탁드려요. 홈 목록의 `todayOneLine`은 아직 null이라, 홈 API를 할 때 `SummaryApi.getSummary(sessionId)`로 채우면 됩…"
   },
   "ev": "`cd backend && ./gradlew test` 통과 - 로컬 전체 기동(`infra/local` compose, Fake AI) + Prism 계약 검증 프록시로 블랙박스 확인 - 요약 점검 8개 통과: 종…",
   "diff": "없음 (03-spec §8.1 `summarize`, 02-design §5.3 `summaries` 초안 그대로)"
  },
  {
   "d": "2026-11-24",
   "t": "14:40",
   "who": "BEA",
   "kind": "PR",
   "ref": "#81",
   "title": "chore(backend): 모듈 안 폴더 구성 규칙과 기존 코드 정리",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/81",
   "did": "`backend/README.md`에 모듈 안 구성 규칙 4가지를 적었다: 다른 모듈은 `api/`만 사용, 커지면 기능별 하위 패키지, HTTP 타입은 컨트롤러 옆 `XxxDtos`, 공개 인터페이스 이름은 `XxxApi`(새 모듈부터). - 규칙에 맞춰 옮겼다: `account`를 …",
   "handoff": {
    "to": "BEB",
    "text": "옮긴 파일이 모두 BE-B 담당(`account`, `schedule`, `summary/query`)이에요. 리뷰 부탁드려요. 진행 중인 브랜치는 import 경로가 바뀝니다: `com.anbu.account.auth.*` · `com.anbu.account.elder.*`, `Che…"
   },
   "ev": "`cd backend && ./gradlew test --rerun` 96개 통과 (`ModuleBoundaryTest` 포함, #80 머지 뒤 main과 같은 내용 위에서) - 로컬 전체 기동 + Prism 계약 …",
   "diff": "없음. 요약을 한 모듈로 합친 것은 02-design §5의 모듈 구성(대화 요약 1개 모듈)과 같고, 생성(BE-A) · 조회(BE-B) 담당은 하위 패키지로 그대로 나뉜다."
  },
  {
   "d": "2026-11-26",
   "t": "12:40",
   "who": "BEA",
   "kind": "PR",
   "ref": "#88",
   "title": "contract: 보호자 알림 Web Push payload (위험·미응답·주의)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/88",
   "did": "`openapi.yaml`에 보호자 알림 Web Push payload `GuardianAlertPushPayload` 추가: `title`(`안전 확인` · `미응답` · `주의`, 03 §4.3 알림 이름), `body`(rules.yaml `alerts` 문구를 채운 문장), `t…",
   "goals": {
    "G09": "doing"
   },
   "conns": [
    5,
    9
   ],
   "handoff": {
    "to": "A",
    "text": "보호자 앱 `sw.js`: `push`에서 `title` · `body`로 알림을 띄우고, 누르면 `url`(`/guardian/result/{date}`, 기존 결과 화면)을 열어 주세요. 고령자 앱과 같은 방식이에요. 고령자가 여럿이면 `elderId`로 구분할 수 있어요."
   },
   "ev": "`pnpm gen:api` → `pnpm --filter @anbu/elder-pwa check` · `pnpm --filter @anbu/guardian-pwa check` 통과 (11/25). 생성 타입에 `ti…",
   "diff": "없음 (03-spec에 비어 있던 보호자 알림 payload를 채움)"
  },
  {
   "d": "2026-11-26",
   "t": "15:44",
   "who": "BEA",
   "kind": "PR",
   "ref": "#86",
   "title": "feat(be-call): 녹음·질문 음성을 S3 녹음 버킷에 저장 (G14)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/86",
   "did": "녹음·질문 음성 저장(`QuestionAudioStorage`)이 `ANBU_STORAGE_BUCKET`이 있으면 그 S3 버킷에, 비어 있으면 지금처럼 `ANBU_STORAGE_DIR` 폴더에 저장한다. 키는 02-design §5.3 그대로라 DB와 호출하는 쪽은 바뀌지 않는다. -…",
   "goals": {
    "G14": "doing"
   },
   "conns": [
    12
   ],
   "handoff": {
    "to": "B",
    "text": "서버 `/opt/anbu/run.sh`의 `docker run`에 `-e ANBU_STORAGE_BUCKET=anbu-rec-473366653756`을 넣고 배포해 주세요. 없으면 배포 환경에서도 컨테이너 안 폴더에 저장됩니다. - @JeonWooJin-sw `anbu-ec2-role`…"
   },
   "ev": "`./gradlew test --rerun` 96개 통과 (Docker, 11/25). S3 쪽은 단위 테스트 없음, 로컬은 폴더 저장 경로로 기존 테스트 통과. - 배포 뒤 확인(아직 안 함): 통화 1회 → `a…"
  },
  {
   "d": "2026-11-27",
   "t": "14:11",
   "who": "BEA",
   "kind": "PR",
   "ref": "#89",
   "title": "feat(push): 푸시 구독 저장 API와 지금 안부 알림 발송 — 백엔드 (G09)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/89",
   "did": "`POST /api/push/subscriptions`: 기기 토큰이면 고령자, 아니면 보호자 토큰으로 확인해 구독을 저장한다. 같은 `endpoint`는 소유자·키를 덮어쓴다. 테이블 `push_subscriptions`(02-design §5.3, `V20261125_1`). - 지…",
   "goals": {
    "G09": "doing"
   },
   "conns": [
    5,
    6
   ],
   "handoff": {
    "to": "A",
    "text": "앱 쪽 구현은 `feat/85-push-app` 브랜치(이 PR 위 커밋 하나, `apps/` 9개 파일)에 올려 두었어요. 연결·로그인 직후 알림 허용 → 구독 전송, 고령자 `sw.js` 알림 표시·누르면 `/elder/sessions/{id}`. 그 브랜치로 PR을 올리거나 `gi…"
   },
   "ev": "`./gradlew test --rerun` 96개 통과 (Docker, 11/25). 구독·발송 전용 테스트는 없음. - curl: 토큰 없음·틀림 → 401, `keys` 없음 → 400. - 로컬 실제 크롬(V…",
   "diff": "04-execution-plan §3.2에서 BE-B 몫인 푸시 구독·발송을 BE-A가 구현했다(담당 무관 진행). - `owner_type` 값(`ELDER` · `GUARDIAN`)은 공용 계약에 없는 백엔드 내부 enum이다."
  },
  {
   "d": "2026-11-27",
   "t": "18:03",
   "who": "A",
   "kind": "PR",
   "ref": "#94",
   "title": "feat(pwa): 두 앱 홈 화면 설치 — manifest · 아이콘 · 서비스 워커 (G08)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/94",
   "did": "고령자 앱(`/elder/`)과 보호자 앱(`/guardian/`)을 안드로이드 크롬에서 홈 화면에 설치할 수 있게 했다. 아이콘으로 열면 주소창 없이 전체 화면으로 뜬다. - 각 앱 `public/`에 `manifest.webmanifest`(이름: 안부 / 안부 보호자), 로고로 만…",
   "goals": {
    "G08": "done"
   },
   "handoff": {
    "to": "BEA",
    "text": "G09 앱 쪽은 이 `sw.js` 위에 `feat/85-push-app`의 구독·알림 코드를 얹어서 제가 이어서 할게요."
   },
   "ev": "`pnpm --filter @anbu/elder-pwa check` · `pnpm --filter @anbu/guardian-pwa check` 통과, 두 앱 `vite build` 결과 `index.html`의 m…",
   "diff": "없음 (알림 허용은 G09, 동의 화면은 Q-23 결정 뒤에 한다)"
  },
  {
   "d": "2026-11-27",
   "t": "18:05",
   "who": "BEA",
   "kind": "PR",
   "ref": "#95",
   "title": "contract: 나중에 받기 두 번째 요청은 409 ALREADY_POSTPONED",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/95",
   "did": "`openapi.yaml`: 나중에 받기(`POST /elder/sessions/{sessionId}/postpone`)의 409를 두 경우로 나눔. `SESSION_ENDED`(이미 끝난 세션)와 `ALREADY_POSTPONED`(이미 한 번 미룸). `ALREADY_POSTPONE…",
   "goals": {
    "F04": "doing"
   },
   "conns": [
    5
   ],
   "handoff": {
    "to": "A",
    "text": "고령자 앱 \"나중에 받기\" 버튼: 409 `ALREADY_POSTPONED`면 `details.remindAt`으로 위 문구를 보여 주세요. `SESSION_ENDED`는 기존처럼 끝난 세션 안내예요. - @ahyeon24 백엔드 구현은 #91 나중에 받기 PR에 있어요(계약 머지 뒤 …"
   },
   "ev": "`pnpm gen:api` → `pnpm --filter @anbu/elder-pwa check` · `pnpm --filter @anbu/guardian-pwa check` 통과.",
   "diff": "없음 (03-spec에 정하지 않았던 두 번째 미루기 요청을 채움, Q-22)"
  },
  {
   "d": "2026-11-27",
   "t": "18:06",
   "who": "BEA",
   "kind": "PR",
   "ref": "#96",
   "title": "feat(schedule): 매일 안부 신호 예약 — 로컬 구현과 EventBridge Scheduler · SQS (G09)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/96",
   "did": "커밋 두 개로 나눠 보면 쉬워요(로컬 구현 +248, AWS 구현 +205). 1. **매일 안부 신호 예약(로컬)과 정시 세션 열기** - `schedule/signal`: 예약 인터페이스 `SignalScheduler`(매일 반복 · 일회성), 신호 `ScheduleSignal`, …",
   "goals": {
    "G09": "doing"
   },
   "conns": [
    5,
    6,
    12
   ],
   "handoff": {
    "to": "B",
    "text": "배포 환경에 필요한 것(자세한 건 `schedule/signal/package-info.java`): - 서버 환경변수 `ANBU_SCHEDULE_PROVIDER=aws`, `ANBU_SCHEDULE_AWS_QUEUE_URL` · `_QUEUE_ARN` · `_ROLE_ARN` · `_…"
   },
   "ev": "`./gradlew test` 96개 통과 (이 브랜치 기준, 11/27). - 로컬: 안부 시각을 2분 뒤로 저장 → 그 시각에 `SCHEDULED` 세션이 열리고 질문 7개가 준비됨을 확인. - AWS 리소스가 …",
   "diff": "없음. 400줄을 조금 넘지만(+453) 로컬 · AWS 구현이 같은 인터페이스라 한 브랜치에 커밋만 나눔."
  },
  {
   "d": "2026-11-27",
   "t": "18:15",
   "who": "BEA",
   "kind": "PR",
   "ref": "#108",
   "title": "feat(schedule): 재알림·미응답과 보호자 알림 기반 (G09)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/108",
   "did": "정시 안부:** 기기를 연결한 고령자만 세션을 연다. 첫 알림 기록을 처음 남긴 경우에만 알림을 보내고 10분 뒤 응답 확인을 예약한다. - **응답 확인:** 1차는 아직 `WAITING`이면 재알림 후 2차를 예약. 2차는 미응답(`NO_ANSWER`)으로 기록하고 보호자에게 R-1…",
   "goals": {
    "G09": "doing",
    "F04": "doing"
   },
   "conns": [
    5,
    6
   ],
   "handoff": {
    "to": "BEB",
    "text": "계정 모듈 `account.api`에 세 가지를 더했어요. 담당 보호자(`getGuardianId`), 기기 연결 여부(`isDeviceLinked`), 안부 시각 목록(`getCallTimes`). 구현은 `AccountApiImpl` · `ElderRepository`예요. 확인 부…"
   },
   "ev": "`./gradlew test` 96개 통과 (main `cdc631a` 위 이 브랜치 기준, 11/27). `DialogSessionServiceTest`는 `AccountApi` 대역에 새 메서드만 더함(새 테스트…",
   "diff": "02-design §5.3에 `session_reminders`(첫 알림 · 재알림 시각) 테이블을 더함. 같은 신호가 두 번 와도 알림이 한 번만 가게 하려고(이슈 #91에 적어 둠)."
  },
  {
   "d": "2026-11-27",
   "t": "18:18",
   "who": "A",
   "kind": "PR",
   "ref": "#105",
   "title": "feat(guardian): 홈 오늘 판정 · 완료 카드 상세 · 어제 · 다음 안부 (G16)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/105",
   "did": "보호자 홈 카드를 상태별로 나눴다: 예정 / 진행 중(5초마다 새로 불러옴) / 완료 · 부분 완료 / 미응답(빨간 표시 + [다시 보내기]). - 완료 · 부분 완료 카드: 시각 · 통화 길이, 한 줄 요약, 오늘 판정, 살펴볼 질문 3줄(위험 → 주의 → 미확인 → 정상 순), \"N…",
   "goals": {
    "G16": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "BEB",
    "text": "`GET /api/guardian/elders`의 `todayOneLine`이 항상 `null`이에요(`ElderService.toSummary`). 03-spec §3.2에는 오늘 상태 한 줄을 주게 돼 있어요. 지금은 홈이 `/checks`를 한 번 더 불러서 채우고 있어요. - @…"
   },
   "ev": "`pnpm --filter @anbu/guardian-pwa check` 통과, `vite build` 통과 - 로컬 compose(Fake AI) + PC 크롬 두 탭(보호자 · 고령자): 가입 → 설정 → 연결 …"
  },
  {
   "d": "2026-11-27",
   "t": "18:18",
   "who": "B",
   "kind": "PR",
   "ref": "#100",
   "title": "infra(aws): main 배포 — 서버 실행 설정 레포화 · 화면 S3 배포 · 녹음 S3 연결",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/100",
   "did": "`infra/aws/server/run.sh` · `anbu-backend.service`: 서버에만 있던 실행 설정을 레포로. SSM `/anbu/*`를 한 번에 읽어 **값이 있는 것만** 넘긴다 — DB, AI 키(둘 다 있으면 `google`, 아니면 `fake`), VAPID …",
   "goals": {
    "G17": "doing"
   },
   "conns": [
    11,
    12
   ],
   "lv": [
    [
     12,
     1,
     1
    ]
   ],
   "handoff": {
    "to": "BEA",
    "text": "AI 키 두 개(`GEMINI_API_KEY`, `GOOGLE_TTS_API_KEY`)를 카톡 말고 다른 방법으로 주세요. SSM `/anbu/ai/*`에 넣고 재시작하면 실제 AI로 바뀌어요. #89 머지되면 VAPID 키도 같은 방식으로 넣을게요 - @heejudy 화면은 `anbu…"
   },
   "ev": "`anbu-aws.sh start` → RDS · EC2 켜짐, 상태 확인 통과 (start 실제 검증) - `deploy` → 서버 로그 `AI=fake 푸시=끔 녹음=s3://anbu-rec-…`, Flyway …"
  },
  {
   "d": "2026-11-27",
   "t": "18:32",
   "who": "BEA",
   "kind": "PR",
   "ref": "#107",
   "title": "fix(account): 고령자 목록의 오늘 한 줄 요약 채우기 (G16)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/107",
   "did": "`GET /api/guardian/elders`의 `todayOneLine`이 항상 `null`이던 것을, 오늘 마지막 세션의 요약 한 줄로 채운다 (03-spec §3.2). - 요약은 세션이 끝난 뒤 비동기로 만들어지므로, 끝났어도 아직 요약이 없으면 `null`이다. 대화 전·진행…",
   "goals": {
    "G16": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "A",
    "text": "보호자 홈이 `/checks`를 한 번 더 부르지 않고도 목록의 `todayOneLine`으로 한 줄 문구를 채울 수 있다. 홈 완료 카드의 질문별 판정은 여전히 `/checks`에서 읽는다."
   },
   "ev": "`cd backend && ./gradlew test --rerun` — 97개 통과 (Docker, 11/27) - `GuardianElderListApiTest`: 요약이 있는 완료 세션은 한 줄이 내려오고, 요…",
   "diff": "없음 (03-spec §3.2대로 맞춘다)"
  },
  {
   "d": "2026-11-28",
   "t": "15:13",
   "who": "BEA",
   "kind": "PR",
   "ref": "#111",
   "title": "feat(summary): 기간별 안부 이력 조회 (F06)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/111",
   "did": "`GET /api/guardian/elders/{elderId}/checks/history?from=&to=` (03-spec §8.2, openapi `getCheckHistory`): - 기간(Asia/Seoul, 양 끝 포함) 안에서 세션이 있는 날만 날짜 오름차순으로 돌려준다. …",
   "goals": {
    "F06": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "A",
    "text": "#104 이번 주 줄 · 기록 탭 달력에 이 API를 붙이시면 돼요. 세션이 없는 날은 목록에 없어요. - @ahyeon24 안부 결과 조회 컨트롤러(`CheckResultController`)에 이력 엔드포인트를 더했고, `summary` · `dialog` · `schedule`의 …"
   },
   "ev": "`./gradlew test` 111개 통과 (main 위 이 브랜치 기준, 11/27). `CheckHistoryApiTest` 4개: 날짜별 마지막 세션의 상태 · 판정 · 한 줄 · 알림 여부(날짜 오름차순),…",
   "diff": "없음 (계약 `getCheckHistory` 그대로)"
  },
  {
   "d": "2026-11-28",
   "t": "15:13",
   "who": "BEA",
   "kind": "PR",
   "ref": "#110",
   "title": "feat(schedule): 위험 즉시 · 이어지는 불편 주의 보호자 알림 (F03 · F05)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/110",
   "did": "`judge`(`JudgeApi`)를 `JudgeService`가 맡는다. 판정 결과는 그대로 돌려주고, 그 뒤 보호자 알림을 보낸다. - **R-01 위험:** 질문 중 위험 발언이 있으면 즉시 \"위험 상황이 감지되었어요\". 지난 대답을 읽기 전에 보내서 늦어지지 않는다. - **R-…",
   "goals": {
    "F03": "doing",
    "F05": "doing"
   },
   "conns": [
    9
   ],
   "handoff": {
    "to": "BEB",
    "text": "판정 `judge`를 부르는 쪽은 그대로예요. `JudgeApi` 구현이 `JudgeService`로 바뀌었고 `Judge`는 판정만 해요. rules.yaml 문구 두 항목을 더했어요. - @heejudy 보호자 앱 `sw.js`에서 위험 · 주의 알림(#88 모양, `title` 안…"
   },
   "ev": "`./gradlew test` 107개 통과 (main 위 이 브랜치 기준, 11/27). `CautionAlertsTest`: 연속 날수 계산(건너뛰는 날 · 끊기는 날 · 지병 같은 병끼리). - `verifyC…",
   "diff": "없음. 03-spec §4.1 문구의 `{days}` · `{category}` 채우는 말을 rules.yaml에 정함."
  },
  {
   "d": "2026-11-28",
   "t": "15:13",
   "who": "BEA",
   "kind": "PR",
   "ref": "#109",
   "title": "feat(schedule): 나중에 받기 — 30분 뒤 재알림과 미룬 세션의 미응답 확정 (F04)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/109",
   "did": "`POST /api/elder/sessions/{sessionId}/postpone` (03-spec §4.2, 계약 #95): - 기기 토큰 고령자의 세션만 받는다. 남의 세션은 404. - 요청 시각 + 30분에 다시 알리도록 예약하고 200 `{remindAt}`. - 세션당 1회…",
   "goals": {
    "F04": "doing"
   },
   "conns": [
    5
   ],
   "handoff": {
    "to": "A",
    "text": "고령자 앱 \"나중에 받기\" 버튼을 이 API에 붙여 주세요. 409 `ALREADY_POSTPONED`면 `details.remindAt`으로 03-spec §4.2 문구를 보여 주시면 돼요. - @ahyeon24 모듈 밖 변경: `ErrorCode.ALREADY_POSTPONED`(4…"
   },
   "ev": "`./gradlew test` 97개 통과 (main 위 이 브랜치 기준, 11/27). `ApiExceptionHandlerTest`에 `ALREADY_POSTPONED` 상태 코드 확인. - 나중에 받기 흐름(다…",
   "diff": "즉시 안부(ring-now) 세션은 나중에 받기 뒤 다시 알림만 하고 미응답 · R-10은 보내지 않음(정시 세션만 미응답 확정). 03-spec에 즉시 안부의 나중에 받기 처리가 없어 정함. - 남의 세션 404는 공통 오류 형식이 아님(즉시 안부와 같음, Q-22 미정)."
  },
  {
   "d": "2026-11-28",
   "t": "15:15",
   "who": "A",
   "kind": "PR",
   "ref": "#113",
   "title": "feat(elder): 통화 닫기·음성 물결·60초 제한·재전송·위험 종료 화면",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/113",
   "did": "#101 고령자 통화 화면을 명세(03 §9.2 · §5.3 · §5.2)에 맞췄습니다. 나중에 받기는 다음 PR로 나눕니다. - **말 끝 감지(§9.2):** 말한 뒤 약 2초 조용하면 자동으로 보냅니다. 말을 시작하지 않으면 5초 뒤 보내고, 서버가 \"한 번 더\"로 다시 묻습니다.…",
   "goals": {
    "G13": "doing"
   },
   "conns": [
    8
   ],
   "handoff": {
    "to": "BEA",
    "text": "앱을 끄거나 중간에 나가면 세션이 `IN_PROGRESS`로 계속 남습니다. 명세(03 §5.3, §10 \"대화 중단 → 부분 완료 기록\", NFR-06)에는 `PARTIAL`로 기록하라고 되어 있는데, 몇 분 동안 대답이 없으면 끊긴 걸로 볼지는 정해져 있지 않고, main과 열린 P…"
   },
   "ev": "`pnpm --filter ./apps/elder-pwa build` 통과 - 말 끝 감지 시뮬레이션 9가지 모두 기대대로: 조용함 · 켜질 때 딸깍 · 짧은 잡음 · 계속 나는 소음 → 5초 뒤 전송 / 바로 말하…",
   "diff": "말을 시작하지 않을 때 5초 뒤 보내는 값은 명세에 없어 정했습니다(`call/endpoint.ts`의 `NO_SPEECH_MS`). - 위험 종료 뒤 109 안내(목업 E-09b)는 명세에 없어 넣지 않았습니다."
  },
  {
   "d": "2026-11-28",
   "t": "15:20",
   "who": "A",
   "kind": "PR",
   "ref": "#116",
   "title": "feat(guardian): 홈 진행 점·부분 완료 묶음·첫 안부 카드와 아래 탭·설정 화면",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/116",
   "did": "#102 1차입니다. #105(보호자 홈 1차)에 이어 홈을 목업에 맞추고, 아래 탭과 설정 화면을 붙였습니다. 있는 API(`GET /elders`, `GET .../settings`, `GET /checks?date=`)만 씁니다. - **진행 중(G-09e):** \"진행 중 · 8…",
   "goals": {
    "G16": "doing",
    "G06": "doing"
   },
   "conns": [
    2,
    3,
    10
   ],
   "ev": "`pnpm --filter ./apps/guardian-pwa build` 통과 - 로컬 fake 모드에서 확인: 부분 완료 카드(개수 · 묶인 줄), 아래 탭 오늘 ↔ 설정 이동, 설정 화면 값, 로그아웃",
   "diff": "목업 G-13의 잠시 멈추기 · 알림 받기 · 하루 요약 · 어르신 삭제 · 탈퇴, 홈의 이번 주 줄은 명세 · 계약에 없거나 API가 아직 없어 넣지 않았습니다. - 부분 완료에서 묻지 못한 질문은 종류를 알 수 없어(결과에 답한 질문만 옴) \"묻지 못한 N개\"로 적습니다. 목업은 \"…"
  },
  {
   "d": "2026-11-28",
   "t": "15:28",
   "who": "BEA",
   "kind": "PR",
   "ref": "#120",
   "title": "feat(elder): 나중에 받기 — 30분 뒤에 받기 버튼과 미뤘어요 화면",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/120",
   "did": "닫힌 #114를 다시 올린 PR입니다(#113 머지 뒤 브랜치가 자동 rebase되어 #114가 예전 커밋에 멈춘 채 다시 열 수 없게 됨). 내용은 #114와 같고, 리뷰·댓글은 #114에 있습니다. 고령자 앱에 나중에 받기(FR-09, 03 §4.2, 목업 E-06b · E-06c)…",
   "goals": {
    "G13": "doing"
   },
   "conns": [
    5
   ],
   "handoff": {
    "to": "BEA",
    "text": "현재 세션 조회의 `canPostpone`이 `ElderSessionService` 81·82줄에서 항상 `false`로 고정되어 있고, #109와 다른 열린 PR에서도 바뀌지 않는 것 같습니다. 이 값이 `true`가 되어야 버튼이 보여서, 지금은 머지돼도 화면에 나오지 않습니다. 세…"
   },
   "ev": "`pnpm --filter ./apps/elder-pwa build` 통과 - #109의 응답(`{ remindAt }`, `409 ALREADY_POSTPONED` + `details.remindAt`, `SESS…"
  },
  {
   "d": "2026-11-28",
   "t": "15:28",
   "who": "BEA",
   "kind": "PR",
   "ref": "#119",
   "title": "feat(guardian): 설정 고치기 모드와 안부 시간 휠",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/119",
   "did": "#102 2차입니다. 닫힌 #117을 다시 올린 PR입니다(#116 머지 뒤 브랜치가 자동 rebase되어 #117이 예전 커밋에 멈춘 채 다시 열 수 없게 됨). 내용은 #117과 같고, 리뷰·댓글은 #117에 있습니다. 처음 설정 뒤에도 설정을 보고 고칠 수 있게 했습니다(01 FR…",
   "goals": {
    "G16": "done",
    "G06": "done"
   },
   "conns": [
    2
   ],
   "ev": "`pnpm --filter ./apps/guardian-pwa build` 통과 - 로컬 fake 모드(PC)에서 확인: 안부 시간 · 질문 · 정보·건강·약을 고쳐 [저장]하면 설정 화면에 바뀐 값이 보이고, 다시…",
   "diff": "설정 1 · 3 · 4단계 화면은 명세가 아직 정해지지 않아(Q-28) 목업 기준으로 했습니다. - 이름 고치기는 설정 저장 계약에 없어 넣지 않았습니다."
  },
  {
   "d": "2026-11-28",
   "t": "15:37",
   "who": "BEA",
   "kind": "PR",
   "ref": "#121",
   "title": "fix(dialog): 통화 후속 — 나중에 받기 가능 여부 · 통화 중 판정 null · 말 없는 녹음 · 끊긴 통화",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/121",
   "did": "#113 · #114 · #116 · #117을 로컬에서 함께 검증하다 찾은 백엔드 문제 네 가지를 커밋 하나씩 고쳤습니다. - **나중에 받기 가능 여부:** 현재 세션의 `canPostpone`이 항상 `false`라 [30분 뒤에 받기]가 보이지 않았습니다. 통화 시작 전(`WAI…",
   "goals": {
    "F04": "doing",
    "F01": "doing",
    "G15": "doing",
    "G16": "doing"
   },
   "conns": [
    5,
    8,
    9,
    10
   ],
   "handoff": {
    "to": "A",
    "text": "계약이 두 군데 바뀌었습니다. `pnpm gen:api`로 타입을 다시 만들어 주세요. - 고령자 앱: 말 끝 감지가 `no-speech`로 끝났을 때 대답 제출에 `noSpeech=true`를 같이 보내 주세요(`call/flow.ts`). 보내지 않아도 지금과 같이 동작합니다. - …"
   },
   "ev": "`./gradlew test` 116개 통과 (11/28, Docker) - 새 테스트: 나중에 받기 전후 `canPostpone` · 통화 중 안부 결과(판정 null) · `noSpeech` → 분석 없이 RET…",
   "diff": "계약(`packages/contracts`)을 `contract/` 브랜치가 아니라 이 브랜치에서 바꿨습니다(`AnswerView.result` null 허용, 대답 제출 `noSpeech`). 백엔드 수정과 한 번에 보기 위해서입니다. - 끊긴 통화로 보는 기준(마지막 대답 뒤 10분…"
  },
  {
   "d": "2026-11-28",
   "t": "15:42",
   "who": "BEA",
   "kind": "PR",
   "ref": "#123",
   "title": "feat(dialog): 대체 질문·고정 안내 음성을 미리 만들어 두고 합성 없이 쓰기 (G11 · F01)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/123",
   "did": "대체 문장 9개(기본 6 · 지병 3)와 고정 안내 2개(재질문 · 위험 종료)의 음성을 실제 Google TTS(`ko-KR-Chirp3-HD-Aoede`, 속도 0.85)로 한 번 만들어 `backend/src/main/resources/system-audio/`에 넣었습니다. 서버…",
   "goals": {
    "G11": "done",
    "F01": "done"
   },
   "conns": [
    7,
    8
   ],
   "handoff": {
    "to": "BEB",
    "text": "`question` 모듈에 `SystemAudio` 인터페이스(`question/api`)를 새로 두었고 `ElderSessionService`가 씁니다. 봐 주세요. - 대체 문장이나 안내 문장을 고치면 `system-audio/`의 mp3도 같은 목소리·속도로 직접 다시 만들어 바꿔…"
   },
   "ev": "`./gradlew test` 119개 통과 (11/28, Docker, origin/main #121 병합 뒤) - 새 테스트: 대체 문장은 합성 없이 저장 음성 · 약 이름 문장과 직접 질문만 합성 · 재질문과 …",
   "diff": "02-design §5.3은 고정 안내 음성을 S3 `system-audio/`에 두도록 적었습니다. 시연 범위에서 단순하게 가려고 안내와 대체 문장 음성을 모두 앱 리소스에 파일로 넣고 S3는 쓰지 않습니다. 두 문서에 반영했습니다. - 03-spec §5.1은 음성 준비에 실패하면 …"
  },
  {
   "d": "2026-11-28",
   "t": "15:45",
   "who": "A",
   "kind": "PR",
   "ref": "#122",
   "title": "feat(elder): 알림·마이크 권한 화면과 안부 전화 푸시 알림, 대기 화면 자동 확인",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/122",
   "did": "#106 1차입니다. 고령자 폰이 안부 전화 알림을 받게 했습니다(01 FR-06 · FR-07, 03 §4.2, 목업 E-02 · E-05). - **권한 화면(E-02):** 연결 번호를 넣은 뒤 알림 · 마이크 허용을 한 화면에서 받습니다. 허용하지 않은 것만 [허용] 버튼이 보이…",
   "goals": {
    "G09": "doing"
   },
   "conns": [
    5
   ],
   "ev": "`pnpm --filter ./apps/elder-pwa build` 통과 - 안드로이드 폰(USB `adb reverse`) + 로컬 백엔드(fake, VAPID 키 설정): - 연결 번호 입력 → 권한 화면 → …",
   "diff": "알림 `url`(`/elder/sessions/{id}`) 대신 앱 첫 화면(`/elder/`)을 엽니다. 고령자 앱은 화면마다 주소가 따로 없고, 앱이 열리면 현재 세션 조회로 안부 전화 화면을 띄우기 때문입니다. 배포에서 없는 주소로 열려 오류가 나는 일도 막습니다. - 고령자 본인…"
  },
  {
   "d": "2026-11-28",
   "t": "23:31",
   "who": "BEA",
   "kind": "PR",
   "ref": "#128",
   "title": "docs: 기본 질문 6개→5개, 기억 카테고리 설명 제거 (F02)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/128",
   "did": "기본 질문 6개→5개, 기억(`MEMORY`) 카테고리 설명 제거: `03-spec`(§2 표·순서·`totalQuestions` 예시 8→7·R-22·대체 문장 개수·화면 ①), `02-design`(대체 문장 8개), `open-judgment-values`, `docs/README…",
   "goals": {
    "F02": "doing"
   },
   "ev": "`MEMORY|기억|기본 6` 검색으로 남은 곳이 위 두 곳과 계약·생성 파일뿐인지 확인",
   "diff": "기본 질문 6개(잠·식사·통증·복약·기분·기억)를 5개로 줄인 결정을 문서에 반영했다(이슈 #124)."
  },
  {
   "d": "2026-11-28",
   "t": "23:31",
   "who": "BEA",
   "kind": "PR",
   "ref": "#127",
   "title": "feat(guardian): 설정 화면 기본 질문에서 기억 제거 (F02)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/127",
   "did": "보호자 앱 설정 화면(Step5)의 기본 질문 목록에서 기억을 빼 5개(잠·식사·몸·약·기분)로 줄였다. 전체 개수·예상 시간도 기본 5 기준으로 계산된다. - `results.ts`의 `CATEGORY_LABEL`(`Record<Category, …>`)의 `MEMORY` 라벨은 남긴…",
   "goals": {
    "F02": "doing"
   },
   "conns": [
    2
   ],
   "handoff": {
    "to": "A",
    "text": ": `apps/guardian-pwa` 담당이라 리뷰를 요청한다. 백엔드(`feat/124-remove-memory-backend`)가 머지되면 서버의 `totalQuestions`도 5 기준이 된다."
   },
   "ev": "`apps/guardian-pwa` 타입 검사·빌드 통과 (작업 세션에서 실행)",
   "diff": "03-spec §2의 \"기본 6\"을 5로 줄였다(기억 카테고리 삭제, 이슈 #124)."
  },
  {
   "d": "2026-11-28",
   "t": "23:31",
   "who": "BEA",
   "kind": "PR",
   "ref": "#126",
   "title": "feat(question): 기본 질문에서 기억 제거 — 백엔드·catalog (F02)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/126",
   "did": "기본 질문을 6개에서 5개(잠·식사·통증·복약·기분)로 줄였다. 질문 생성이 기억(`MEMORY`) 질문을 만들지 않고, 설정의 전체 질문 수(`totalQuestions`)는 \"기본 5 + 병 수 + 직접 질문 수\"가 된다. - `packages/catalog`의 기억 대체 문장·질문…",
   "goals": {
    "F02": "doing"
   },
   "conns": [
    2,
    7
   ],
   "handoff": {
    "to": "A",
    "text": ": 이 PR이 머지되면 서버가 `totalQuestions` 최소 6(기본 5 + 병 1)을 내려보낸다. `openapi.yaml`의 최소값 7은 #125(`contract/` 브랜치)에서 6으로 바꾼다. 그때까지 `results.ts`의 `MEMORY` 라벨은 지우지 않는다. - 같이…"
   },
   "ev": "`backend`에서 `./gradlew test verifyCatalog verifyCatalogFiles verifyContractEnums` 통과 (작업 세션에서 실행) - 테스트 갱신: `QuestionGen…",
   "diff": "03-spec §2·04-execution-plan F02의 \"기본 6영역\"을 5영역으로 줄였다(기억 카테고리 삭제). 문서 수정은 `docs/124-remove-memory-docs` PR에 있다."
  },
  {
   "d": "2026-11-29",
   "t": "00:08",
   "who": "A",
   "kind": "PR",
   "ref": "#129",
   "title": "fix(app): #121 계약 반영 — 진행 중 판정 null 처리와 말 없음 알리기",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/129",
   "did": "백엔드 #121에서 바뀐 계약을 앱에 반영했어요. - `pnpm gen:api`로 두 앱의 생성 타입을 새로 만들었어요. `AnswerView.result`가 이제 null일 수 있고, `noSpeech` 필드가 생겼어요. - 어르신 앱: 5초 동안 말이 없어서 녹음이 끝나면 대답을 보…",
   "goals": {
    "G13": "doing",
    "G16": "doing"
   },
   "conns": [
    8,
    10
   ],
   "handoff": {
    "to": "BEA",
    "text": "통화 도중 앱을 새로고침하고 [받기]를 다시 누르면 통화 시작(`startSession`)이 1번 질문부터 다시 줘요. 이미 답한 질문은 저장된 응답이 그대로 돌아오고, 새로 한 대답은 버려져요. 진행 중인 세션이면 아직 답하지 않은 질문부터 주도록 바꿔 주실 수 있을까요? 명세에 정해…"
   },
   "ev": "`pnpm -F elder-pwa build`, `pnpm -F guardian-pwa build`: 타입 검사와 빌드 통과 - 로컬 백엔드(#121 반영)에서 확인 - 어르신 앱에서 말하지 않고 기다리면 같은 질문…"
  },
  {
   "d": "2026-11-29",
   "t": "00:09",
   "who": "A",
   "kind": "PR",
   "ref": "#130",
   "title": "feat(push): 어르신 앱 설치 안내와 보호자 알림 받기 — 구독 · 알림 표시 · 누르면 안부 상세 (G09) (#1…",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/130",
   "did": "어르신 앱: 설치 안내(E-00, #106)** - 연결 전인 폰에서 브라우저 탭으로 열면 \"홈 화면에 추가해 주세요\" 화면이 먼저 나와요. 삼성 인터넷과 크롬 탭이 있고, 각각 3단계예요. 삼성 인터넷으로 열면 그 탭이 먼저 선택돼요. - [다음]을 누르면 연결 번호 화면으로 가요. …",
   "goals": {
    "G09": "done",
    "G08": "doing"
   },
   "conns": [
    5
   ],
   "ev": "`pnpm -F elder-pwa -F guardian-pwa check`, 두 앱 빌드 통과 - PC 크롬(로컬 백엔드) - 보호자: 알림 허용 → `push_subscriptions`에 `GUARDIAN` 구독이…",
   "diff": "#103은 \"로그인하면 알림 허용을 묻는다\"인데, 홈의 [켜기] 카드와 설정 줄로 물어요. 브라우저는 사용자가 버튼을 누른 직후에만 허용 창을 띄울 수 있어서, 로그인 요청을 기다린 뒤에 바로 묻는 방식은 막힐 수 있어요."
  },
  {
   "d": "2026-11-29",
   "t": "00:18",
   "who": "BEA",
   "kind": "PR",
   "ref": "#132",
   "title": "feat(contract): 카테고리 값 MEMORY 삭제와 기존 기억 질문·답 기록 정리 (F02)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/132",
   "did": "기본 질문에서 기억을 뺀 #124(#126~#128)의 뒤를 이어, 공용 값 자체를 지운다. - `packages/contracts`: `Category`에서 `MEMORY`를 지워 7종으로, `TotalQuestions` 최소값 7→6 · 설명 \"기본 5\" - 생성 파일 재생성: 백엔…",
   "goals": {
    "F02": "done"
   },
   "conns": [
    2,
    7,
    10
   ],
   "ev": "마이그레이션: 로컬 DB 실제 데이터(`MEMORY` 질문 110 · 답 46)에서 트랜잭션 안에 실행하고 롤백해 확인. 질문 959→849, 답 430→384, 번호 빈 자리 0, 고아 답 0, 외래 키 복원 - …",
   "diff": "03-spec §2 카테고리 enum에서 `MEMORY`를 제거했다(계약 변경). 기본 질문 6→5는 #124에서 이미 반영했다."
  },
  {
   "d": "2026-11-29",
   "t": "00:18",
   "who": "A",
   "kind": "PR",
   "ref": "#131",
   "title": "feat(guardian): 홈 이번 주 줄과 안부 상세 녹음 듣기 (F06)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/131",
   "did": "홈 이번 주 줄 (목업 G-09)** - 기간별 이력(`GET .../checks/history`, 이번 주 월~일)으로 날짜 칸을 그려요. - 완료: 초록 체크 · 주의: 빨간 체크 · 부분 완료: 연한 초록 − · 미응답: 회색 × - 오늘: 초록 테두리 · 아직 안 온 날: 회색 …",
   "goals": {
    "F06": "doing"
   },
   "conns": [
    10
   ],
   "ev": "`pnpm -F guardian-pwa check`, 빌드 통과 - PC 크롬(로컬 백엔드) - 홈에 이번 주 줄이 보여요. 부분 완료한 날은 연한 초록 −, 주의가 있는 오늘은 빨간 체크로 보여요. - 표시가 있는…",
   "diff": "녹음 듣기: #104 이슈에는 \"질문마다 재생\"이라고 되어 있지만, 목업 G-10처럼 카드 하나로 만들고 질문별 녹음을 이어서 재생해요. 명세(§9.5 ④)는 \"통화 내용 원문을 재생한다\"고만 해서 목업을 따랐어요."
  },
  {
   "d": "2026-11-29",
   "t": "01:17",
   "who": "BEA",
   "kind": "PR",
   "ref": "#135",
   "title": "feat(contract): 안부 결과에 질문 음성 임시 주소 questionAudioUrl 추가 (F06)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/135",
   "did": "`openapi.yaml`: 안부 결과 `answers[]`(`AnswerView`)에 `questionAudioUrl`(AI가 읽어 준 질문 음성 S3 임시 URL, `string | null`)을 추가하고 required에 넣음. 통화가 끝나고 48시간이 지났거나, 음성 없이 자막만…",
   "goals": {
    "F06": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "A",
    "text": "안부 상세 녹음 듣기(#104, `RecordingCard`)에서 질문마다 `questionAudioUrl` → `audioUrl` 순서로 이어 재생해 주세요. 둘 중 null인 것은 건너뛰면 돼요. - @ahyeon24 백엔드 구현은 이 브랜치 위에 쌓은 PR(`feat/133-rec…"
   },
   "ev": "`pnpm gen:api` 재생성 변경 없음 → `pnpm --filter @anbu/elder-pwa check` · `pnpm --filter @anbu/guardian-pwa check` 통과.",
   "diff": "03-spec §8.2 · §9.5 ④는 대답 녹음(`audioUrl`)만 내려 주고 그것만 재생하게 되어 있었습니다. 보호자가 어떤 질문에 대한 대답인지 소리로도 알 수 있도록 질문 음성 주소를 추가했고, 명세도 같이 고쳤습니다."
  },
  {
   "d": "2026-11-29",
   "t": "01:18",
   "who": "BEA",
   "kind": "PR",
   "ref": "#137",
   "title": "feat(contract): 통화 시작이 진행 중이면 이어서 물을 질문을 돌려준다는 설명으로 수정",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/137",
   "did": "`openapi.yaml` 통화 시작(`startSession`) 설명과 200 응답 설명을 고침: 세션이 이미 진행 중이면 아직 답이 끝나지 않은 첫 질문(모든 질문에 답했으면 마지막 질문)을 돌려준다. **응답 형식은 그대로**예요. - 03-spec §5.1 `startSessio…",
   "conns": [
    7
   ],
   "handoff": {
    "to": "A",
    "text": "고령자 앱은 고칠 게 없어요. 통화 중 새로고침한 뒤 [받기]를 누르면, 시작 응답의 `question.no`가 1이 아닐 수 있어요. 진행 점은 지금처럼 `question.no`로 그리면 맞아요. - @ahyeon24 백엔드 구현은 이 브랜치 위에 쌓은 PR(`fix/134-resum…"
   },
   "ev": "`pnpm gen:api` 재생성 변경 없음 → `pnpm --filter @anbu/elder-pwa check` · `pnpm --filter @anbu/guardian-pwa check` 통과.",
   "diff": "03-spec §5.1과 계약은 통화 시작 때 항상 \"첫 질문\"을 돌려준다고 되어 있었습니다. 통화 중 새로고침하면 처음부터 다시 묻게 되는 문제가 있어서, 진행 중이면 이어서 물을 질문을 돌려주도록 바꿨습니다. 02-design §3 \"대화 도중 서버가 바뀌어도 이어진다\"와 같은 방향…"
  },
  {
   "d": "2026-11-29",
   "t": "01:18",
   "who": "BEA",
   "kind": "PR",
   "ref": "#136",
   "title": "feat(be-data): 안부 결과에 질문 음성·대답 녹음 임시 주소 채우기 (F06)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/136",
   "did": "안부 결과 조회(`GET /api/guardian/elders/{elderId}/checks`)가 질문마다 두 음성의 S3 임시 주소를 채워 줍니다. 지금까지는 `audioUrl`이 항상 null이었습니다. - `audioUrl`: 그 질문의 **마지막 시도** 대답 녹음(`answer…",
   "goals": {
    "F06": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "A",
    "text": "보호자 화면은 계약 PR에 적은 대로 `questionAudioUrl` → `audioUrl` 순서로 재생하면 돼요(#104). - @JeonWooJin-sw 배포 서버는 이미 녹음 버킷을 읽고 있어서(EC2 역할) 권한은 그대로일 것으로 봐요. 배포 뒤 주소로 재생되는지 한 번 확인 …"
   },
   "ev": "`cd backend && ./gradlew test` 121개 통과. - 추가 테스트(`CheckResultServiceTest`): 통화 종료 48시간 뒤면 두 주소 null · 녹음 버킷이 없으면 두 주소 nu…",
   "diff": "`questionAudioUrl` 추가는 계약 PR에 적었습니다. 그 밖에는 없음 (02-design §5.3 \"음성 48시간 삭제\" · 03-spec §8.2 그대로)."
  },
  {
   "d": "2026-11-29",
   "t": "01:19",
   "who": "BEA",
   "kind": "PR",
   "ref": "#138",
   "title": "fix(be-call): 진행 중인 통화를 다시 시작하면 답이 끝나지 않은 질문부터 이어서 묻는다",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/138",
   "did": "통화 시작(`POST /api/elder/sessions/{sessionId}/start`)이 이어서 물을 질문을 돌려줍니다(`ElderSessionService.startSession`). - 처음 시작(`WAITING`): 지금처럼 1번 질문. - 이미 진행 중(`IN_PROGRES…",
   "conns": [
    7
   ],
   "handoff": {
    "to": "A",
    "text": "앱은 그대로 두면 돼요. 알려진 한계: 재질문을 기다리던 중 새로고침하면 앱이 1차 시도로 다시 보내서, 저장된 `RETRY`가 다시 와요. 그래서 \"한 번 더 말씀해 주세요\"를 한 번 더 듣게 되고, 그 대답은 버려져요."
   },
   "ev": "`cd backend && ./gradlew test` 120개 통과. - 추가 테스트(`ElderDialogApiTest`): 2번까지 답한 진행 중 세션 → 3번 · 마지막 시도가 `RETRY`인 질문 → 그 질…",
   "diff": "통화 시작이 진행 중일 때 이어서 물을 질문을 돌려주는 것은 계약 PR에 적었습니다. 그 밖에는 없음."
  },
  {
   "d": "2026-11-29",
   "t": "01:21",
   "who": "BEA",
   "kind": "PR",
   "ref": "#139",
   "title": "feat(guardian): 녹음 듣기에서 질문 음성과 대답 녹음을 번갈아 이어 재생 (F06)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/139",
   "did": "안부 상세 녹음 듣기(`RecordingCard`)가 질문마다 질문 음성(`questionAudioUrl`) → 대답 녹음(`audioUrl`) 순서로 이어 재생합니다. 둘 중 null인 것은 건너뛰고, 두 주소가 모두 없으면 지금처럼 \"녹음은 지워졌어요\"가 보여요. 재생 목록을 만드는…",
   "goals": {
    "F06": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "A",
    "text": "담당 폴더라 리뷰 부탁드려요. 재생 중 표시 \"듣는 중 · n / 전체\"의 전체가 이제 질문 수가 아니라 음성 파일 수(질문 + 대답)예요. 질문 단위로 보여 주고 싶으면 말씀해 주세요."
   },
   "ev": "`pnpm --filter @anbu/guardian-pwa check` · `build` 통과. - 실제 재생은 백엔드(#136) 배포 뒤 확인할 예정이에요.",
   "diff": "질문 음성까지 재생하는 것은 계약 PR #135에 적었습니다(03-spec §9.5 ④를 같이 고침). 그 밖에는 없음."
  },
  {
   "d": "2026-11-29",
   "t": "18:12",
   "who": "A",
   "kind": "PR",
   "ref": "#140",
   "title": "feat(guardian): 기록 탭 — 한 달 달력 상태 점과 고른 날 요약 (F06)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/140",
   "did": "기록 탭 (목업 G-11)** - 아래 탭에 \"기록\"을 추가했어요(오늘 · 기록 · 설정). - 한 달 달력: ‹ › 로 달을 바꿔요. 이번 달보다 뒤로는 넘어가지 않아요. 보이는 칸 전체의 이력(`GET .../checks/history`)을 한 번에 불러와요. - 날짜 아래 점은 목…",
   "goals": {
    "F06": "doing"
   },
   "conns": [
    10
   ],
   "ev": "`pnpm -F guardian-pwa check`, 빌드 통과 - PC 크롬(로컬 백엔드) - 기록 탭 이번 달 달력에서 부분 완료한 날은 회색, 주의가 있는 날은 주황 점이 찍혀요. - 아래 요약을 누르면 안부 …"
  },
  {
   "d": "2026-11-29",
   "t": "18:29",
   "who": "BEA",
   "kind": "PR",
   "ref": "#144",
   "title": "feat(be-ai): 전사된 대답 분류용 LLM 용도 CLASSIFY 추가",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/144",
   "did": "전사된 대답을 분류할 LLM 용도 `LlmPurpose.CLASSIFY`를 추가했어요. 다음 PR(대화 분석을 전사 → 분류 두 번 호출로 나눔)에서 씁니다. 이 PR만으로는 동작이 바뀌지 않아요. - 모델 `gemini-3.5-flash-lite`, 시도 1회당 4초 (`anbu.ai…",
   "goals": {
    "G13": "doing"
   },
   "conns": [
    8
   ],
   "handoff": {
    "to": "BEB",
    "text": "리뷰 부탁해요. 대화 분석 전환 PR #145가 이 브랜치 위에 쌓여 있어요."
   },
   "ev": "`GeminiLlmProviderTest`에 CLASSIFY 요청(응답 형식 · 생각 단계) 확인을 추가했어요. - `./gradlew test`: 단위 테스트 4개 클래스(`GeminiLlmProviderTest`…",
   "diff": "03-spec §8.3 `generateText`의 용도에 `CLASSIFY`가 추가돼요. 문서는 다음 PR에서 두 번 호출 구조와 함께 고쳤어요."
  },
  {
   "d": "2026-11-29",
   "t": "18:29",
   "who": "BEA",
   "kind": "PR",
   "ref": "#143",
   "title": "feat(be-call): 질문 생성 프롬프트 v2와 대체 질문을 짧게 답할 수 있는 한 가지 질문으로 (G11)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/143",
   "did": "질문 생성 프롬프트를 v2로 바꾸고 대체 질문을 다듬었습니다. 어르신이 '네·아니요'나 짧은 말로 답할 수 있게 한 가지만 묻습니다. 지병 질문은 측정·관리 여부가 아니라 그날 증상을 묻습니다. - **프롬프트:** `packages/catalog/prompts/question-gene…",
   "goals": {
    "G11": "done"
   },
   "conns": [
    7
   ],
   "handoff": {
    "to": "BEB",
    "text": "대체 문장이 바뀌어 `QuestionGenerationServiceTest`의 기대값을 새 문장으로 고쳤습니다. 다른 테스트에서 DB에 넣는 예시 문장(\"혈당은 재 보셨어요?\" 등)은 대체 문장과 상관없어 그대로 두었습니다. - 이른 안부 시간의 \"아직 안 먹었어요\", 복용 약이 없는 …"
   },
   "ev": "`./gradlew test` 122개 통과 (11/29, Fake AI, main `62e9974` 기준) - **실호출 테스트** (11/29, `gemini-3.5-flash-lite`, 운영과 같은 요청 형태…",
   "diff": "03-spec §2: 고혈압·당뇨 대체 질문을 측정 여부(\"혈압/혈당은 재 보셨어요?\")에서 그날 증상을 묻는 문장으로 바꿨습니다. 측정기가 없는 집도 있고 상태를 묻지 않기 때문입니다. 식사·복약·관절염 문장과 약 이름 틀도 다듬었습니다. §2 표를 같이 고쳤습니다. - 이슈 #142…"
  },
  {
   "d": "2026-11-29",
   "t": "18:30",
   "who": "BEA",
   "kind": "PR",
   "ref": "#145",
   "title": "feat(be-ai): 대답 분석을 전사 전용 모델과 전사 문장 분류 두 번 호출로 나눔",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/145",
   "did": "대답 분석을 두 번 호출로 나눴어요. 지금까지는 flash-lite가 녹음을 듣고 전사와 분류를 한 번에 했는데, 짧은 '네'를 빈 전사로 놓치고 말소리 없는 녹음에 질문에 맞춘 대답을 지어냈어요(아래 실호출 결과). - **전사 (`SttProvider.transcribe`)**: `…",
   "goals": {
    "G13": "doing"
   },
   "conns": [
    8
   ],
   "handoff": {
    "to": "BEB",
    "text": "리뷰 부탁해요. 앞 PR #144(CLASSIFY 용도)가 먼저 머지돼야 해요. - 운영 주의: `gemini-3.5-transcribe`는 Google 쪽 한도가 Tier 1에서 **하루 100회**예요. 어르신 한 명이 하루 8번쯤 답하면 약 12명분이라, 시연은 되지만 늘리려면 등…"
   },
   "ev": "실호출 테스트 (11/29, 운영 코드와 같은 요청 형태의 스크립트, 키·녹음 원본은 남기지 않음) - 입력: 03-spec §10.1 S01~S10 실제 사람 녹음(m4a) 10개, Chirp 3 HD 합성 대답 …",
   "diff": "02-design D-04 · §5.1 I-08 · §7, 03-spec §7 · §8.3: 대답 분석을 1회 호출(녹음으로 전사와 분류를 함께)에서 2회 호출(전사 전용 모델 → 녹음 없이 전사 문장 분류)로 나눴어요. 1회 호출은 말소리 없는 녹음에서 대답을 지어냈고, 같은 녹음에도…"
  },
  {
   "d": "2026-11-29",
   "t": "21:48",
   "who": "BEA",
   "kind": "PR",
   "ref": "#146",
   "title": "fix(elder): 마이크를 통화 시작 때 한 번 열어 대답 앞부분이 잘리지 않게 (G13)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/146",
   "did": "질문이 끝나자마자 대답하면 앞부분이 잘려 서버로 갔어요. 질문 재생이 끝난 뒤에 질문마다 마이크(`getUserMedia`)를 새로 열어서, 여는 동안 한 말이 녹음되지 않았기 때문이에요. - 마이크는 통화를 시작할 때 `openMic()`로 한 번 열고, 통화가 끝날 때(다 마침 · …",
   "goals": {
    "G13": "doing"
   },
   "handoff": {
    "to": "A",
    "text": "담당 폴더라 리뷰 부탁드려요. 고친 곳은 `call/audio.ts`와 `call/flow.ts` 두 파일이에요. - e2e의 음성 주입기(`e2e/src/fixtures.ts`, `chore/e2e-playwright`)는 `getUserMedia`가 불릴 때 질문 번호를 보고 테스트…"
   },
   "ev": "`pnpm --filter @anbu/elder-pwa check` · `build` 통과. - 실기기에서 질문 끝나자마자 대답했을 때 첫마디가 전사되는지는 아직 확인 못 했어요.",
   "diff": "03-spec §9.2 ⑤ \"질문 재생이 끝난 뒤에만 마이크가 켜진다\"와 달라요. 질문이 끝나자마자 말한 대답 앞부분이 잘리는 문제 때문에 마이크는 통화 동안 열어 두고 녹음만 재생이 끝난 뒤에 하도록 바꿨어요. 녹음에 질문 음성은 들어가지 않지만, 재생 중에도 휴대폰의 마이크 사용 표…"
  },
  {
   "d": "2026-11-30",
   "t": "16:58",
   "who": "BEA",
   "kind": "PR",
   "ref": "#150",
   "title": "feat(be-call): 미확인 사유를 나눠 기록하고 모호한 대답은 다시 묻지 않음 (G13)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/150",
   "did": "대화 분석: 분류 프롬프트 v4(`answer-classify.v4.txt`)가 `UNCONFIRMED`일 때 사유(`AMBIGUOUS` · `UNRECOGNIZED`)를 고름. Gemini 응답 형식에 `unconfirmedReason` 추가. 전사가 비었거나 사유가 빠지면 `UNRE…",
   "goals": {
    "G13": "doing"
   },
   "conns": [
    8,
    9,
    10
   ],
   "handoff": {
    "to": "BEB",
    "text": "판정(`schedule/Judge` · `JudgeRules` · `JudgeRequest`)과 안부 결과 조회(`summary/query/`)를 고쳤어요. 담당 패키지라 리뷰 부탁해요. `rules.yaml`에 새 키가 필수로 들어가요. - @heejudy `apps/guardian-…"
   },
   "ev": "백엔드 `./gradlew test` 127개 통과(건너뜀 0). 새 테스트: 모호한 대답은 RETRY 없이 다음 질문(`ElderDialogApiTest`), 사유 구분·빠진 사유는 `UNRECOGNIZED`(`A…",
   "diff": "03-spec §4.1 세션 판정 규칙을 바꿨습니다(모호한 대답은 '주의' 비율에서 뺌). 문서 반영은 계약 PR(#147)에 있습니다. - J-08: 모호한 대답은 다시 묻지 않습니다. 확정 내용은 #147에 있습니다."
  },
  {
   "d": "2026-11-30",
   "t": "16:58",
   "who": "BEA",
   "kind": "PR",
   "ref": "#149",
   "title": "feat(contract): 미확인 사유(모호함·알아듣지 못함) 추가와 재질문 기준 문서 반영 (G13)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/149",
   "did": "`common-enums.schema.json`: 공용 상수 `UnconfirmedReason`(`AMBIGUOUS` 알아들었지만 모호함 · `UNRECOGNIZED` 알아듣지 못함) 추가. - `openapi.yaml`: 안부 결과 `answers[]`(`AnswerView`)에 `u…",
   "goals": {
    "G13": "doing"
   },
   "conns": [
    8,
    10
   ],
   "handoff": {
    "to": "A",
    "text": "안부 결과 대답마다 `unconfirmedReason`이 생겨요. `AMBIGUOUS`는 '보통이에요', `UNRECOGNIZED`는 '확인 필요해요'로 나누는 화면 수정은 이 브랜치 위에 쌓은 PR(`feat/148-unconfirmed-reason`)에 같이 넣었으니 그쪽도 봐 주세…"
   },
   "ev": "이 브랜치만으로(구현 변경 없이) `pnpm gen:api` 재생성 결과 커밋, `pnpm check`(ui · elder · guardian) 통과. - 백엔드 `./gradlew test` 통과 (생성 enum만…",
   "diff": "J-08을 제안(\"`UNCONFIRMED`면 모두 1회 재질문\")과 다르게 확정했습니다. 알아듣지 못한 대답(`UNRECOGNIZED`)만 1회 다시 묻고, 모호한 대답(`AMBIGUOUS`, 예: \"그냥 그래요\")은 기록한 뒤 다음 질문으로 넘어갑니다. 같은 질문을 다시 들어도 같은 …"
  },
  {
   "d": "2026-12-11",
   "t": "10:15",
   "who": "BEA",
   "kind": "PR",
   "ref": "#151",
   "title": "feat(be-call): 짧은 말로 답하는 질문과 잘못 알아들은 대답 바로잡기 (G11·G13)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/151",
   "did": "'예·응' 같은 짧은 대답은 음성 인식이 잘 못 알아듣습니다. 그래서 질문은 짧은 말로 상태를 답하게 묻고, 잘못 알아들은 대답은 분류할 때 질문에 맞게 바로잡아 저장합니다. 커밋 5개로 나눴습니다. - **대답 바로잡기 (G13):** 분류 프롬프트 `answer-classify.v5…",
   "goals": {
    "G11": "doing",
    "G13": "doing"
   },
   "conns": [
    7,
    8
   ],
   "ev": "`./gradlew test` 127개 통과 (Fake AI, Docker 켜고, 커밋 5개 각각에서 실행) - `./gradlew verifyCatalogFiles` 통과 (카탈로그 원본과 백엔드 복사본 일치) -…",
   "diff": "모델(Q-12): 02-design §2 · 03-spec §6 · `docs/README.md` Q-12는 질문 · 분류 `gemini-3.5-flash-lite`, 요약 `gemini-3.8-flash`입니다. 이 PR은 셋 다 `gemini-4-hydrogen`이고 생각 단계를 따…"
  },
  {
   "d": "2026-12-15",
   "t": "19:07",
   "who": "BEA",
   "kind": "PR",
   "ref": "#153",
   "title": "feat(be-summary): 보호자 당일 확인·판정 틀림 기록과 KPI 6개로 변경 (F08)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/153",
   "did": "보호자 당일 결과 확인(K-1): 고령자가 대답을 마친 세션(`COMPLETED` · `PARTIAL`)의 결과를 보호자가 처음 불러온 시각을 `check_opens`에 세션마다 한 번 남김(Flyway `V20261204_1`). 기록에 실패해도 결과 조회는 그대로 줌. - 분류 오류…",
   "goals": {
    "F08": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "BEB",
    "text": "계약 PR(`contract/0-kpi-wrong-result`) 위에 쌓았어요. 계약 PR이 먼저 머지돼야 해요. - 안부 결과 조회(`summary/query/`)를 고쳤어요. 담당 패키지라 리뷰 부탁해요. - @heejudy `ResultPage.tsx` · `guardian.cs…"
   },
   "ev": "백엔드 `./gradlew test` 127개 통과(건너뜀 0), `pnpm check`(ui · elder · guardian) 통과. 새 기능용 테스트는 추가하지 않았고, 기존 테스트만 바뀐 생성자에 맞췄어요. …",
   "diff": "KPI(04 §5.3)를 바꿨습니다. 이전: 통화 완료율 · 미확인 비율 · 알림 정밀도 · 위험 놓침 · 상태 파악 시간. 이후: 보호자 당일 결과 확인 비율 · 고령자 답변 완료율 · 답변 미확인 비율 · 위험 놓침 비율 · 정성적 지표 · 분류 오류 비율. - 목표값은 위험 놓침 …"
  },
  {
   "d": "2026-12-15",
   "t": "19:07",
   "who": "BEA",
   "kind": "PR",
   "ref": "#152",
   "title": "feat(contract): 질문 번호와 질문별 판정 틀림 표시 API 추가 (F08)",
   "url": "https://github.com/JeonWooJin-sw/anbu/pull/152",
   "did": "안부 결과 조회 응답의 `answers[]`에 `questionNo`(세션 안 질문 번호, 1부터) 추가. - 질문별 판정 틀림 표시 API 추가: `PUT /api/guardian/elders/{elderId}/checks/{date}/answers/{questionNo}/wrong-…",
   "goals": {
    "F08": "doing"
   },
   "conns": [
    10
   ],
   "handoff": {
    "to": "A",
    "text": "@ahyeon24 계약 변경이라 양쪽 리뷰 부탁해요. `questionNo`는 필수 값이에요. - 구현 PR(`feat/0-kpi-measurement`)을 이 브랜치 위에 쌓았어요. 이 PR이 먼저 머지돼야 해요."
   },
   "ev": "`pnpm gen:api`를 다시 돌려도 생성 파일에 차이 없음, `pnpm check`(ui · elder · guardian) 통과. - 백엔드는 이 PR에서 바꾸지 않았어요. 구현과 테스트 결과는 구현 PR에 …",
   "diff": "03-spec에 없던 API입니다. 분류 오류 비율(KPI)을 재려고 추가했고, KPI 표(04 §5.3) 변경은 구현 PR에 있습니다."
  }
 ]
};
