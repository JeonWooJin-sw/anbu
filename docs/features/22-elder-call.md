# 22. 고령자 화면 — 연결 번호 입력 · 통화 화면

- 작성: @heejudy · 날짜: 2026-11-23 · 리뷰: @Kangminseong1 (연결점 7·8) · @ahyeon24 (연결점 4)
- 범위: 측정 대상 (11/25 동결) ([04-execution-plan.md §3](../04-execution-plan.md#3-일정))
- 근거: `docs/03-spec.md` §3 기기 연결 · §5 음성 대화 · `AGENTS.md`(재생 뒤에만 마이크) · 화면 목업 E-01 · E-05~E-07 · E-11 · E-12 · 연결점 4 · 7 · 8

## 1. 목표
고령자 폰에서 연결 번호를 넣어 기기를 연결하고, 앱을 열면 현재 세션을 찾아 서버의 `next`(QUESTION · RETRY · END)를 따라 질문 전체에 답한 뒤 완료 화면까지 간다.

## 2. 이렇게 만든다
- **화면 전환** (`App.tsx`): 기기 토큰 없음 → 연결 번호(E-01) / 있음 → 현재 세션 조회 → 대기(E-05) 또는 안부 전화(E-06) → [받기] → 대화(E-07) → 종료(E-11). 오류는 E-12a 인터넷 · E-12b 마이크 · E-12c 연결 끊김(401이면 토큰을 지우고 [번호 다시 넣기]).
- **연결 번호** (`LinkScreen.tsx`): 폰 숫자 키패드, 6자리가 되면 바로 연결. 성공하면 `deviceToken` · `guardianPhone`을 localStorage에 저장.
- **통화 흐름** (`call/flow.ts`): 통화 시작 → [질문 재생 → 재생이 끝난 뒤 녹음 시작 → "다 말했어요" → 대답 제출] 반복. 화면은 단계(준비 중 · 재생 · 듣는 중 · 확인 중)만 받아 그린다.
- **녹음 · 재생** (`call/audio.ts`): poc/one-turn을 옮김. 질문 음성은 Base64 mp3, 녹음은 audio/webm. 마이크는 녹음하는 동안에만 켜고, 오류가 나도 끈다. [받기] 탭에서 오디오를 깨워 둔다(자동 재생 차단 대비).
- **목 서버**: 화면 확인은 `pnpm mock`(Prism), 통화 흐름은 `pnpm --filter @anbu/elder-pwa mock:call`(질문 3개 · 2번 RETRY · 3번 503 한 번 · END, `DANGER=1`이면 위험 종료).

## 3. 다른 사람과의 약속
- API(03-spec): `POST /api/elder/link`, `GET /api/elder/sessions/current`, `POST .../start`, `POST .../answers`(multipart: questionNo · attempt · audio=answer.webm), `POST .../end`.
- 동작 규칙(§5.3): RETRY면 같은 질문을 attempt 2로, 503 TRY_AGAIN이면 같은 녹음으로 한 번만 재전송, 위험 종료(`next: END` + notice)면 안내를 들려주고 끝냄(end의 409 SESSION_ENDED도 완료로 봄).
- 상태값은 공용 상수(`SessionStatus` · `NextAction`)만 쓴다. 기능 스위치 없음.

## 4. 기획서와 다른 점
- "딸에게 전화" → "보호자에게 전화": 관계 정보가 데이터에 없다.
- 대기 화면의 "다음 안부 내일 오전 9:00" 대신 [다시 확인]: 고령자 앱이 다음 안부 시각을 받을 API가 없고, 푸시 전까지 새 세션을 직접 찾게 한다.
- 대화 중 X(중간 종료), 처음 설정 흐름(E-00 · E-02 · E-03 · E-04), 나중에 받기(E-06b), 안전 확인 · 이어서 하기(E-08 ~ E-10)는 이번 범위 밖.
- 녹음은 audio/webm만(계약). PoC의 사파리용 mp4는 뺐다.

## 5. 완료 기준
- [x] 앱을 열면 현재 세션 조회 → 세션 있으면 안부 전화, 없으면 대기 화면
- [x] 질문 음성 재생이 끝난 뒤에만 마이크 켜기, "다 말했어요" → 녹음 업로드
- [x] next에 따라 다음 질문 · 재질문(attempt 2) · 종료, END면 완료 화면
- [x] 6자리 연결 번호 입력 → 기기 토큰 저장, 새로고침해도 유지
- [x] 틀린 번호 · 너무 많이 틀림 문구 구분
- [ ] USB + `adb reverse`로 안드로이드 폰에서 마이크 동작 확인 (통합 테스트 때)

## 6. 확인 방법
- `pnpm check` · `vite build`
- 통화 목 서버로 받기 → 질문 재생(신호음) → 재질문 → 503 재시도 → 완료 → 대기, `DANGER=1`로 위험 종료
- Prism으로 연결 번호 6자리 → 연결 성공 → 현재 세션 조회
- 실제 폰: `adb reverse tcp:5174 tcp:5174` → 폰 크롬 `localhost:5174/elder/`
