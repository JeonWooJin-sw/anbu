# 93. PWA 설치 — 두 앱 홈 화면 설치

- 작성: @heejudy · 날짜: 2026-11-26 · 리뷰: 없음 (프론트 안에서 끝남)
- 범위: 테스트 환경 구성 (2주차) ([04-execution-plan.md §3](../04-execution-plan.md#3-일정))
- 근거: `docs/02-design.md` D-01(안드로이드 크롬 기준) · §4.1(정적 파일 · `index.html` · 서비스 워커 캐시 안 함) · `04-execution-plan.md` §3.2(A 1주차 ①) · 목표 `G08`

## 1. 목표
고령자 앱(`/elder/`)과 보호자 앱(`/guardian/`)을 안드로이드 크롬에서 "홈 화면에 추가"로 설치하고, 아이콘으로 열면 주소창 없이 전체 화면으로 뜨게 한다.

## 2. 이렇게 만든다
- 라이브러리 없이 각 앱 `public/`에 파일을 둔다. Vite가 빌드 때 그대로 복사하고, `index.html`의 `/manifest.webmanifest`에는 앱 주소(`/elder/`, `/guardian/`)를 앞에 붙여 준다.
  - `manifest.webmanifest`: 이름(안부 / 안부 보호자), 시작 주소 · 범위(각 앱 주소), `standalone`, 흰 배경
  - `icon-192.png` · `icon-512.png`: 보호자 앱 로고(초록 바탕 + 흰 말풍선 + 새싹). 512는 안드로이드가 모양을 잘라 쓰는 `maskable`로도 쓴다. 그림은 가운데 안전 영역 안에 있다
  - `icon.svg`: 브라우저 탭 아이콘
  - `sw.js`: 등록만 하는 서비스 워커. 캐시하지 않는다
- `src/main.tsx`에서 `${BASE_URL}sw.js`를 등록한다. 범위가 앱 주소 안이라 두 앱의 서비스 워커가 겹치지 않는다. 등록에 실패해도 화면은 그대로 쓴다.

## 3. 다른 사람과의 약속
없음. 푸시 받기 · 알림 누르기(G09, #85)는 이 `sw.js`에 더한다.

## 4. 기획서와 다른 점
없음. 알림 허용은 G09, 동의 화면은 Q-23 결정 뒤에 한다.

## 5. 완료 기준
- [ ] 두 앱 모두 크롬 DevTools Application → Manifest에서 설치 관련 오류가 없다
- [ ] 안드로이드 크롬에서 두 앱을 각각 홈 화면에 설치할 수 있고, 아이콘과 이름이 보인다
- [ ] 설치한 아이콘으로 열면 주소창 없이 각 앱 첫 화면이 열린다
- [ ] 두 앱의 서비스 워커 범위가 `/elder/`, `/guardian/`로 나뉜다
- [ ] 기존 화면 동작(연결, 로그인, 통화)이 그대로다

## 6. 확인 방법
- `pnpm --filter @anbu/elder-pwa check` · `pnpm --filter @anbu/guardian-pwa check`, 두 앱 `vite build` 결과 `index.html`의 manifest 주소 확인
- PC 크롬: `pnpm dev` → DevTools Application → Manifest · Service workers
- 폰: USB 연결 + `adb reverse tcp:5173 tcp:5173`(보호자) / `tcp:5174 tcp:5174`(고령자) → 폰 크롬에서 `http://localhost:5173/guardian/` 열기 → 메뉴 "홈 화면에 추가"(설치) → 아이콘으로 실행
