# 03. 명세 문서 — 안부 (AI 음성 안부 확인 서비스)

> 이 문서는 구현할 때 따를 **계약**(API·함수·화면·문구·검증 기준)이다. 요구사항 ID는 [01-planning.md §5](01-planning.md#5-요구사항), 모듈·인터페이스 ID(I-xx)와 설계 결정(D-xx)은 [02-design.md](02-design.md)를 따른다.
> 값이 정해지지 않은 항목은 **`미정`** 으로 표기했다. 임의로 채우지 말고 [README 미결 사항](README.md#미결-사항)을 확인할 것.

---

## 1. 공통 규약

**ID 형식**: `guardianId` · `elderId` · `sessionId`는 모두 UUID 문자열이다.

**시각 형식**: API의 시각은 ISO 8601 UTC(`Z`)로 주고받고, 화면에서 `Asia/Seoul`로 바꿔 보여 준다. 안부 시각(`callTime`), 날짜(`date` · `from` · `to`), "2일 연속"의 날짜 경계는 `Asia/Seoul` 기준이다.

### 1.1 인증

| 대상 | 헤더 | 발급 시점 |
|---|---|---|
| 보호자 API | `Authorization: Bearer {accessToken}` | 로그인 |
| 고령자 API | `Authorization: Bearer {deviceToken}` | 기기 연결 |

| 항목 | 수명 |
|---|---|
| 보호자 `accessToken` | 발급 후 **7일**. 갱신 없음. 만료되면 `401` → 다시 로그인 |
| 고령자 `deviceToken` | 만료 없음. 연결이 해제되면 `401` |
| 6자리 연결 번호 | 발급 후 **10분**, 한 번 쓰면 폐기. 만료된 뒤에는 안부 설정 조회(`GET .../settings`)에서 새 번호를 내려 준다. 틀린 번호를 넣는 시도는 같은 IP에서 10분에 **5회**까지만 받는다(초과 시 `429`) |

### 1.2 오류 응답

형식:
```jsonc
{
  "error": {
    "code": "SESSION_ENDED",          // 앱은 이 값만 보고 동작과 문구를 정한다
    "message": "session already ended", // 개발자용 설명 (화면에 그대로 쓰지 않는다)
    "requestId": "b7d2e9f0-4a1c-4e8b-8f3d-6c5a2b1e9d04", // 로그 추적용
    "details": {}                     // 입력값 검증 실패 시 {"fields": {...}} 등
  }
}
```

| HTTP | code | 상황 | 앱 동작 |
|---|---|---|---|
| 400 | `VALIDATION_FAILED` | 입력값 검증 실패, 읽을 수 없는 요청 본문 | `details.fields`로 칸별 오류 표시 |
| 401 | `UNAUTHORIZED` | 토큰이 없거나 만료됨, 기기 연결 해제 | 로그인 화면 / "연결이 끊겼어요" |
| 404 | `LINK_CODE_INVALID` | 연결 번호가 틀리거나 만료됨 | "번호를 다시 확인해 주세요" |
| 409 | `SESSION_ENDED` | 이미 끝난 세션 | 완료 화면 |
| 409 | `ALREADY_POSTPONED` | 이 세션에서 이미 나중에 받기를 했음 | `details.remindAt`이 미래면 "{시각}에 다시 알려 드릴게요", 지났으면 "이번 안부는 더 미룰 수 없어요. 받지 않으시면 보호자에게 알림이 가요" |
| 429 | `TOO_MANY_ATTEMPTS` | 연결 번호를 짧은 시간에 여러 번 틀림 | "잠시 뒤에 다시 해 주세요" |
| 503 | `TRY_AGAIN` | AI 분석 지연 등 오류 | 같은 요청을 한 번 다시 보냄 |

### 1.3 열거값

| 이름 | 값 | 의미 |
|---|---|---|
| 세션 상태 `status` | `WAITING` | 안부 전 |
| | `IN_PROGRESS` | 대화 진행 중 |
| | `COMPLETED` | 모두 답함 |
| | `PARTIAL` | 중간에 끝남 (답한 데까지 저장) |
| | `NO_ANSWER` | 미응답 |
| 세션 판정 `result` | `NORMAL` / `CAUTION` / `DANGER` | 정상 / 주의 / 위험 |
| 질문별 판정 `answers[].result` | 위 3개 + `UNCONFIRMED` | 미확인 포함 |
| 응답 분류 `answer` | `POSITIVE` / `NEGATIVE` / `UNCONFIRMED` | 상태 좋음 / 나쁨 / 판단 어려움 |
| 미확인 사유 `unconfirmedReason` | `AMBIGUOUS` / `UNRECOGNIZED` | 알아들었지만 모호함 / 알아듣지 못함. `UNCONFIRMED`일 때만 값이 있고 아니면 null |
| 다음 동작 `next` | `QUESTION` / `RETRY` / `END` | 다음 질문 / 같은 질문 다시 / 끝 |
| 지병 `diseases[]` | `HYPERTENSION` / `DIABETES` / `ARTHRITIS` | 고혈압 / 당뇨 / 관절염 (최소 1개 이상 선택) |
| 질문 카테고리 `category` | `SLEEP` / `MEAL` / `PAIN` / `MEDICATION` / `MOOD` / `DISEASE` / `CUSTOM` | 잠 / 식사 / 통증 / 복약 / 기분 / 질병 맞춤 / 직접 질문 |

판정·분류 값 중 정의가 비어 있는 부분은 [open-judgment-values.md](open-judgment-values.md)에 모아 두었다.

### 1.4 API 목록

| # | 이름 | Method | URL | 인증 | 모듈 |
|---|---|---|---|---|---|
| 1 | 회원가입 | POST | `/api/guardian/signup` | 없음 | 계정 관리 |
| 2 | 로그인 | POST | `/api/guardian/login` | 없음 | 계정 관리 |
| 3 | 고령자 등록 | POST | `/api/guardian/elders` | 보호자 | 계정 관리 |
| 4 | 고령자 목록·오늘 상태 조회 | GET | `/api/guardian/elders` | 보호자 | 계정 관리·대화 요약 |
| 5 | 안부 설정 조회 | GET | `/api/guardian/elders/{elderId}/settings` | 보호자 | 계정 관리 |
| 6 | 안부 설정 저장 | PUT | `/api/guardian/elders/{elderId}/settings` | 보호자 | 계정 관리 |
| 7 | 기기 연결 | POST | `/api/elder/link` | 없음 | 계정 관리 |
| 8 | 푸시 구독 등록 | POST | `/api/push/subscriptions` | 보호자·고령자 | 일정·알림 |
| 9 | 즉시 안부 시작(시연·테스트용) | POST | `/api/guardian/elders/{elderId}/sessions/ring-now` | 보호자 | 일정·알림 |
| 10 | 나중에 받기 | POST | `/api/elder/sessions/{sessionId}/postpone` | 고령자 | 일정·알림 |
| 11 | 현재 세션 조회 | GET | `/api/elder/sessions/current` | 고령자 | 음성 대화 |
| 12 | 통화 시작 | POST | `/api/elder/sessions/{sessionId}/start` | 고령자 | 음성 대화 |
| 13 | 대답 제출 | POST | `/api/elder/sessions/{sessionId}/answers` | 고령자 | 음성 대화 |
| 14 | 대화 종료 | POST | `/api/elder/sessions/{sessionId}/end` | 고령자 | 음성 대화 |
| 15 | 안부 결과 조회 | GET | `/api/guardian/elders/{elderId}/checks?date={date}` | 보호자 | 대화 요약 |
| 16 | 기간별 안부 이력 조회 | GET | `/api/guardian/elders/{elderId}/checks/history?from={from}&to={to}` | 보호자 | 대화 요약 |

## 2. 질문 카테고리

| 순서 | 코드 (`category`) | 유형 | 필수 | 설명 | 기본 대체 문장 (8초 초과·생성 실패 시) |
|---|---|---|---|---|---|
| 1 | `SLEEP` | 잠 | O | 어젯밤 잠은 어땠는지 | "어젯밤에는 잠을 잘 주무셨나요?" |
| 2 | `MEAL` | 식사 | O | 끼니를 드셨는지 | "오늘 식사는 챙겨 드셨어요?" |
| 3 | `PAIN` | 통증 | O | 아프거나 불편한 곳이 있는지 | "오늘 몸에 아프거나 불편한 곳이 있으세요?" |
| 4 | `MEDICATION` | 복약 | O | 약을 드셨는지 | "오늘 드실 약은 챙겨 드셨어요?" (약 이름 등록 시 `"오늘 드실 {약 이름} 챙겨 드셨어요?"`, 여러 개면 쉼표로 이어 한 문장) |
| 5 | `MOOD` | 기분 | O | 기분 상태 | "오늘 기분은 좀 어떠세요?" |
| 6 | `DISEASE` | 질병 맞춤 질문 | O | 보호자가 고른 병마다 1개 (등록 순, 1~3개) | 아래 지병별 문장 참조 |
| 7 | `CUSTOM` | 직접 질문 | 등록 시 | 보호자가 쓴 문장 그대로, **최대 5개** (등록 순) | 보호자가 등록한 문장 그대로 사용 |

**지병별 맞춤 질문 기본 문장 (`DISEASE`)**:

| 지병 코드 | 화면 표시 | 기본 질문 · 대체 문장 |
|---|---|---|
| `HYPERTENSION` | 고혈압 | "오늘 머리가 아프거나 어지러운 적 있으셨어요?" |
| `DIABETES` | 당뇨 | "오늘 기운이 없거나 식은땀이 난 적 있으셨어요?" |
| `ARTHRITIS` | 관절염 | "오늘 무릎이나 관절은 괜찮으세요?" |

- 전체 질문 수 = 기본 5 + 질병 맞춤(선택한 병 수) + 직접 질문(등록한 수)
- 카테고리와 순서는 서버가 정하며 기본 순서는 `SLEEP → MEAL → PAIN → MEDICATION → MOOD → DISEASE(등록 순) → CUSTOM(등록 순)`이다 (D-02).

## 3. 모듈 명세: 계정 관리 (A.1)

보호자 계정, 고령자 정보·안부 설정, 고령자 기기 연결을 관리한다.

### 3.1 함수

| 함수 | 입력 | 출력 | 역할 |
|---|---|---|---|
| `signUp` | 이메일, 비밀번호, 이름 | 보호자 ID | 보호자 계정을 만든다. |
| `login` | 이메일, 비밀번호 | 토큰 | 로그인 토큰을 발급한다. |
| `registerElder` | 보호자 ID, 고령자 정보 | 고령자 ID, 연결 번호 | 지병·동의를 저장하고 6자리 연결 번호를 만든다. (직접 질문은 `saveSettings`로 저장한다) |
| `listElders` | 보호자 ID | 고령자 목록·오늘 상태 | 담당 고령자 목록과 오늘 안부 진행·판정 요약을 조회한다. |
| `getSettings` | 보호자 ID, 고령자 ID | 고령자 설정·질문 구성 | 고령자의 지병·복약 정보·안부 시각·직접 질문·연결 상태를 조회한다. |
| `saveSettings` | 고령자 ID, 안부 시간, 직접 질문 (지병·복약 선택) | 저장 결과 | 설정을 저장하고 `registerSchedule`로 안부 시각을 반영한다. |
| `linkDevice` | 6자리 번호 | 기기 토큰 | 고령자 기기를 연결한다. |
| `resolveElder` | 기기 토큰 | 고령자 ID | 연결된 기기인지 확인한다. 연결이 없거나 끊긴 토큰이면 실패. 음성 대화(고령자 앱 API)에 제공한다 (I-02). |
| `getElderSettings` | 고령자 ID | 지병(등록 순) · 복약 이름 · 직접 질문(등록 순) | 세션을 열 때 음성 대화에 제공한다 (I-02). |
| `checkLink` | 보호자 ID, 고령자 ID | 연결 여부 | 대화 요약에 제공한다 (I-06). |

### 3.2 API

#### 회원가입 — `POST /api/guardian/signup`

```http
POST /api/guardian/signup HTTP/1.1
Content-Type: application/json
```
```jsonc
{
  "email": "kim@example.com",   // 로그인 이메일
  "password": "********",       // 비밀번호
  "name": "김보호"              // 보호자 이름
}
```
응답 `201 Created`
```jsonc
{
  "guardianId": "3f8a1c2e-5b7d-4e9a-8c1f-2a6b4d9e0f15"              // 보호자 ID
}
```

#### 로그인 — `POST /api/guardian/login`

```jsonc
{
  "email": "kim@example.com",
  "password": "********"
}
```
응답 `200 OK`
```jsonc
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",  // 이후 API에 쓸 토큰
  "guardianId": "3f8a1c2e-5b7d-4e9a-8c1f-2a6b4d9e0f15"                           // 보호자 ID
}
```

#### 고령자 등록 — `POST /api/guardian/elders`

인증: 보호자
```jsonc
{
  "name": "이고령",                  // 고령자 이름
  "guardianPhone": "010-0000-0000", // 보호자 연락처. 고령자 화면의 [보호자에게 전화]에 쓴다
  "diseases": ["HYPERTENSION"],     // 지병 (1개 이상 필수: HYPERTENSION | DIABETES | ARTHRITIS)
  "consent": true                   // 건강 정보 수집·이용 동의 (false면 등록 불가)
}
```
응답 `201 Created`
```jsonc
{
  "elderId": "7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07",                     // 고령자 ID
  "linkCode": "482915"              // 고령자 폰에 입력할 6자리 연결 번호
}
```

#### 고령자 목록·오늘 상태 조회 — `GET /api/guardian/elders`

인증: 보호자 · 보호자 홈 화면에서 담당 고령자 목록과 오늘 안부 상태를 조회한다.

응답 `200 OK`
```jsonc
{
  "elders": [
    {
      "elderId": "7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07",
      "name": "이고령",
      "linked": true,                               // 기기 연결 완료 여부
      "callTime": "09:00",                          // 매일 안부 시각
      "todayStatus": "COMPLETED",                   // WAITING | IN_PROGRESS | COMPLETED | PARTIAL | NO_ANSWER
      "todayResult": "CAUTION",                     // NORMAL | CAUTION | DANGER | null (WAITING·IN_PROGRESS·NO_ANSWER 시 null)
      "todayOneLine": "무릎 통증 외에는 평소와 비슷하세요"  // 오늘 상태 한 줄 (대화 완료 전이면 null)
    }
  ]
}
```

#### 안부 설정 조회 — `GET /api/guardian/elders/{elderId}/settings`

인증: 보호자 · 예: `{elderId}` = `7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07`

응답 `200 OK`
```jsonc
{
  "elderId": "7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07",
  "name": "이고령",
  "guardianPhone": "010-0000-0000",             // 보호자 연락처
  "diseases": ["HYPERTENSION"],                 // 등록된 지병 코드 목록
  "medications": ["혈압약"],                     // (선택) 등록된 약 이름 목록 (없으면 [])
  "callTime": "09:00",
  "customQuestions": ["산책은 다녀오셨어요?"],   // 직접 질문 (최대 5개)
  "totalQuestions": 7,                          // 기본 5 + 질병 맞춤 1 + 직접 1
  "linked": true,                               // 기기 연결 완료 여부
  "linkCode": null                              // 미연결 시 유효한 6자리 연결 번호 (연결 완료 시 null)
}
```

#### 안부 설정 저장 — `PUT /api/guardian/elders/{elderId}/settings`

인증: 보호자 · 예: `{elderId}` = `7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07` (`diseases` · `medications`도 함께 수정할 수 있다)
```jsonc
{
  "callTime": "09:00",                        // 매일 안부 시각
  "guardianPhone": "010-0000-0000",           // (선택) 보호자 연락처 수정
  "diseases": ["HYPERTENSION"],               // (선택) 지병 목록 수정 (전달 시 1개 이상: HYPERTENSION | DIABETES | ARTHRITIS)
  "medications": ["혈압약"],                  // (선택) 복약 이름 목록, 복약 질문 문장 반영용 (없으면 [])
  "customQuestions": ["산책은 다녀오셨어요?"]   // 직접 질문 (최대 5개)
}
```
응답 `200 OK`
```jsonc
{
  "callTime": "09:00",        // 저장된 안부 시각
  "totalQuestions": 7         // 기본 5 + 질병 맞춤 1 + 직접 1
}
```

#### 기기 연결 — `POST /api/elder/link`

인증: 없음 · 고령자 앱이 호출한다. 보호자가 자기 화면(고령자 등록 응답 또는 안부 설정 조회의 `linkCode`)에 나온 6자리 번호를 **고령자 폰의 연결 화면에 직접 입력**한다. 고령자는 번호를 다루지 않는다.
```jsonc
{
  "code": "482915"                  // 보호자에게 받은 6자리 번호
}
```
응답 `200 OK`
```jsonc
{
  "deviceToken": "dT7kQ2xLm9VbR4nZ",  // 고령자 앱이 저장해 두고 쓸 토큰
  "guardianPhone": "010-0000-0000",   // [보호자에게 전화] 버튼에 쓸 번호. 앱이 저장해 둔다
  "elderId": "7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07"                        // 고령자 ID
}
```

## 4. 모듈 명세: 일정·알림 (A.2)

안부 시각에 대화를 시작시키고, 대답을 판정해 알림을 보낸다. 시각 신호는 EventBridge → SQS로 받는다.

### 4.1 함수

| 함수 | 입력 | 출력 | 하는 일 |
|---|---|---|---|
| `registerSchedule` | 고령자 ID, 안부 시각 | 없음 | EventBridge에 고령자별 매일 반복 스케줄(시간대 `Asia/Seoul`)을 만들거나 바꾼다. |
| `onCallTime` | 고령자 ID (SQS 신호) | 없음 | 세션을 열고(I-01, 이때 그날 질문이 준비된다) 고령자에게 "안부 전화가 왔어요" 알림을 보낸다. 10분 뒤 응답 확인을 일회성 스케줄로 예약한다. |
| `ringNow` | 보호자 ID, 고령자 ID | 세션 정보 | 시연·테스트용으로 정시 스케줄을 기다리지 않고 즉시 세션을 열고 고령자 기기에 안부 푸시를 발송한다. |
| `onCheckAnswered` | 세션 ID (SQS 신호) | 없음 | 통화가 시작되지 않았으면 한 번 더 알린다. 그래도 받지 않으면 미응답으로 기록하고 보호자에게 알린다. 통화 시작 여부 확인과 미응답 기록은 음성 대화 api(`getSessionStatus` · `markNoAnswer`)로 한다. |
| `postpone` | 세션 ID | 다시 알릴 시각 | 나중에 받기. 30분 뒤 재알림을 일회성 스케줄로 예약한다. |
| `judge` | 세션 ID · 고령자 ID · 날짜(Asia/Seoul) · 세션 상태, 질문별 번호 · 카테고리 · 지병 · 분류 · 위험 여부 | 세션 판정, 질문별 판정 | 규칙표로 판정하고(지난 기록은 음성 대화 api `getRecentAnswers`로 조회), **위험이면 즉시, 주의는 누적 조건을 만족할 때** 보호자에게 알린다. 판정 결과는 돌려주기만 하고 저장은 음성 대화가 한다. 음성 대화가 위험 발언 즉시와 통화 종료 때 부른다. |
| `subscribe` | 사용자, 구독 정보 | 없음 | Web Push 구독을 저장한다. |
| `sendPush` | 사용자, 문구 | 없음 | 저장된 구독으로 Web Push를 보낸다. |

- 시간 규칙:

  | 항목 | 값 |
  |---|---|
  | 응답 확인 대기 (`onCallTime` → `onCheckAnswered`) | 알림 후 **10분** |
  | 재알림 횟수 | **1회**. 재알림 후 다시 10분 뒤에도 통화가 없으면 `NO_ANSWER` 기록 + 보호자 미응답 알림 |
  | 나중에 받기 지연 (`postpone`) | 요청 시각 + **30분** |
  | 나중에 받기 횟수 | 세션당 **1회**. 두 번째 요청은 `409 ALREADY_POSTPONED` + `details.remindAt`(첫 예약 시각) (§1.2, §4.2) |
  | 미응답 확정까지 | 알림 후 최대 **20분**, 나중에 받기를 쓴 경우 최대 **50분** |
  | 끊긴 통화 (`CHECK_CALL_IDLE`) | 통화 중 마지막 대답(없으면 통화 시작) 뒤 **10분** 동안 대답이 없으면 답한 데까지 판정하고 `PARTIAL`(모두 답했으면 `COMPLETED`)로 닫는다 (NFR-06) |

- **예약 방식**: 응답 확인과 나중에 받기는 모두 EventBridge Scheduler **일회성 스케줄**(실행 후 자동 삭제)로 만들고, 대상은 안부 시각 신호와 같은 SQS 큐다. 스케줄 이름은 `anbu-check-{sessionId}-1`, `anbu-check-{sessionId}-2`, `anbu-postpone-{sessionId}`처럼 세션 ID로 지어 같은 예약이 두 번 만들어지지 않게 한다. SQS 지연 메시지(최대 15분)는 쓰지 않는다. 신호를 받았을 때 이미 통화가 시작됐거나 끝난 세션이면 아무것도 하지 않는다. 끊긴 통화 확인만 예외로, 통화를 시작할 때 예약하고(`anbu-idle-{sessionId}-{예약 시각}`) 그사이 대답이 이어졌으면 마지막 대답 시각부터 다시 예약한다.

- **질문별·세션 판정 및 보호자 알림 규칙**:
  - **질문별 판정 (`answers[].result`)**:
    - `risk: true` → `DANGER`
    - `answer: "NEGATIVE"` → `CAUTION` (단, `CUSTOM` 직접 질문은 `risk: true`가 아니면 `NORMAL`로 기록하여 자유 문장 오탐 방지)
    - `answer: "POSITIVE"` → `NORMAL`
    - `answer: "UNCONFIRMED"` (알아듣지 못해 1회 재질문한 뒤에도, 또는 모호한 대답) → `UNCONFIRMED`
  - **세션 판정 (`result`)**:
    - 질문별 판정 중 가장 심한 값을 따른다 (`DANGER` > `CAUTION` > `NORMAL`).
    - 모든 질문이 `NORMAL`/`UNCONFIRMED`이되 답한 질문의 절반 이상이 알아듣지 못한(`UNRECOGNIZED`) `UNCONFIRMED`이면 `CAUTION`. 모호한 대답(`AMBIGUOUS`)은 세지 않는다(`rules.yaml`의 `unconfirmed_caution_reasons`).
    - `PARTIAL`은 답한 질문만으로 판정하며, `WAITING` · `IN_PROGRESS` · `NO_ANSWER`는 `result: null`.
  - **보호자 알림 발송 규칙 (`rules.yaml` 기준, 알림 코드 `NO_ANSWER` / `CAUTION` / `DANGER`)**:
    - `R-01` (`DANGER` · 안전 확인): 질문 중 `risk: true` 발생 시 **즉시(10초 이내)** 보호자에게 `"위험 상황이 감지되었어요"` 발송. 통화는 고정 안내 문장 뒤에 끝낸다(§5.3).
    - `R-10` (`NO_ANSWER` · 미응답): 1차 알림 후 10분 대기 → 1회 재알림 → 다시 10분 뒤에도 미응답(`NO_ANSWER`) 확정 시 **즉시** 보호자에게 `"{시각} 안부를 안 받으셨어요"` 발송.
    - `R-20` (`CAUTION` · 복약 주의): `MEDICATION` 카테고리 **2일 연속 `NEGATIVE`** 시 `"이틀 연속 약을 안 드셨대요"` 발송.
    - `R-21` (`CAUTION` · 통증·질병 주의): `PAIN` 또는 동일 `DISEASE` 카테고리 **2일 연속 `NEGATIVE`** 시 `"어제부터 몸이 불편하다고 하셨어요"`(또는 해당 부위 요약) 발송.
    - `R-22` (`CAUTION` · 수면·식사·기분 주의): 같은 카테고리에서 **2일 연속 `NEGATIVE`** 시 카테고리별 주의 알림 발송.
    - **연속 판단과 결측일**: 오늘 대답이 `NEGATIVE`이고, 어제·그제 중 **가장 최근의 유효한 대답**(`POSITIVE` 또는 `NEGATIVE`)도 `NEGATIVE`이면 연속으로 본다. 미응답(`NO_ANSWER`)이거나 그 질문이 `UNCONFIRMED`였거나 묻지 못한 날은 유효하지 않은 날로 보고 **하루까지** 건너뛴다. 어제·그제가 모두 유효하지 않으면 연속이 아니다. 날짜 경계는 `Asia/Seoul` 기준이며, 기준 일수는 2일로 고정한다.
    - **반복 발송**: 연속이 이어지는 동안 그날 통화가 끝날 때마다 **1회** 보낸다. 문구는 날수만 바꾼다(2일이면 "이틀 연속 …", 3일 이상이면 "{n}일 연속 …"). `n`은 오늘부터 같은 방식으로 거슬러 올라가며 이어진 `NEGATIVE` 날의 수다. 같은 세션에서 같은 규칙·카테고리의 알림은 한 번만 보낸다.
    - 하루짜리 단독 `CAUTION`은 알림을 보내지 않고 화면에만 표시한다. 같은 분류 결과가 들어오면 항상 같은 판정과 알림이 나온다(NFR-05).

### 4.2 API

#### 푸시 구독 등록 — `POST /api/push/subscriptions`

인증: 보호자 또는 고령자 · 고령자·보호자 앱이 알림 허용 후 한 번 호출
```jsonc
{
  "endpoint": "https://fcm.googleapis.com/fcm/send/cX9...",  // 브라우저 푸시 서버 주소
  "keys": {
    "p256dh": "BNcRdreALRFX...",        // 암호화 키
    "auth": "tBHItJI5svbpez7KI4CCXg"    // 인증 키
  }
}
```
응답 `201 Created`
```jsonc
{
  "subscribed": true                    // 등록 완료
}
```

**고령자 기기 안부 전화 Web Push payload**:
```jsonc
{
  "title": "안부 전화가 왔어요",
  "body": "눌러서 받아 주세요",
  "sessionId": "a41e8b7c-2d5f-4c9e-a1b3-7f6d0e2c8412",
  "url": "/elder/sessions/a41e8b7c-2d5f-4c9e-a1b3-7f6d0e2c8412"
}
```

**보호자 알림 Web Push payload** (위험 R-01 · 미응답 R-10 · 주의 R-20~22):
```jsonc
{
  "title": "안전 확인",                                  // 알림 이름 (§4.3): DANGER 안전 확인 · NO_ANSWER 미응답 · CAUTION 주의
  "body": "위험 상황이 감지되었어요",                     // rules.yaml alerts 문구를 채운 문장
  "type": "DANGER",                                     // NotificationType
  "elderId": "7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07",
  "date": "2026-11-12",                                 // 안부 날짜 (Asia/Seoul)
  "url": "/guardian/result/2026-11-12"                  // 누르면 그날 안부 결과
}
```

| 종류 | `title` | `body` 예 |
|---|---|---|
| `DANGER` (R-01) | 안전 확인 | 위험 상황이 감지되었어요 |
| `NO_ANSWER` (R-10) | 미응답 | 9시 안부를 안 받으셨어요 |
| `CAUTION` (R-20~22) | 주의 | 이틀 연속 약을 안 드셨대요 |

#### 즉시 안부 시작 (시연·테스트용) — `POST /api/guardian/elders/{elderId}/sessions/ring-now`

인증: 보호자 · 본문 없음 · 예: `{elderId}` = `7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07`
- 정시 스케줄을 기다리지 않고 즉시 세션을 열고(`WAITING`) 고령자 기기에 안부 전화 웹 푸시를 발송한다.

응답 `201 Created`
```jsonc
{
  "sessionId": "a41e8b7c-2d5f-4c9e-a1b3-7f6d0e2c8412",
  "status": "WAITING",
  "scheduledAt": "2026-11-12T05:05:00Z"
}
```

#### 나중에 받기 — `POST /api/elder/sessions/{sessionId}/postpone`

인증: 고령자 · 본문 없음 · 예: `{sessionId}` = `a41e8b7c-2d5f-4c9e-a1b3-7f6d0e2c8412`

응답 `200 OK`
```jsonc
{
  "remindAt": "2026-11-12T00:30:00Z"   // 다시 알릴 시각
}
```

두 번째 요청 `409 Conflict` (세션당 1회)
```jsonc
{
  "error": {
    "code": "ALREADY_POSTPONED",
    "message": "session already postponed",
    "requestId": "c3f81a2e-7b4d-4e19-9a6c-2d8e5f0b7a13",
    "details": {
      "remindAt": "2026-11-12T00:30:00Z"   // 첫 나중에 받기의 예약 시각
    }
  }
}
```
앱은 `remindAt`이 아직 미래면 응답을 못 받고 다시 보낸 경우로 보고 "{시각}에 다시 알려 드릴게요"만 안내하고, 이미 지났으면 받기를 재촉하지 않고 "이번 안부는 더 미룰 수 없어요. 받지 않으시면 보호자에게 알림이 가요"라고 안내한다(미응답이 확정되면 R-10에 따라 보호자에게 알림이 간다).

### 4.3 알림 종류와 문구

| 알림 | 시점 | 수신자 | 문구 |
|---|---|---|---|
| 안부 전화 | 보호자가 정한 시각 (하루 1회) | 고령자 | "안부 전화가 왔어요" / "눌러서 받아 주세요" |
| 미응답 | 다시 알려도 받지 않을 때 | 보호자 | "9시 안부를 안 받으셨어요" |
| 주의 | 불편한 대답이 이어질 때 (**누적 조건을 만족할 때만**. 하루짜리 주의는 알림 없이 화면에만 표시) | 보호자 | "어제부터 무릎이 아프다고 하셨어요", "이틀 연속 약을 안 드셨대요" |
| 안전 확인 | 위험 감지 시 | 보호자 | "위험 상황이 감지되었어요" |

## 5. 모듈 명세: 음성 대화 (A.3)

안부 대화를 진행한다. 호출 순서: **통화 시작 → 대답 제출(질문 수만큼 반복) → 대화 종료**

### 5.1 함수

| 함수 | 입력 | 출력 | 하는 일 |
|---|---|---|---|
| `openSession` | 고령자 ID, 안부 시각, 시작 방식(`SCHEDULED` 정시 / `RING_NOW` 즉시 안부 시작) | 세션 ID | 세션을 만들고, 고령자 정보·질문 설정을 읽어(I-02) 질문 목록을 정한 뒤 그날 질문 문장·음성을 준비한다(I-03). 일정·알림이 호출한다 (I-01). 같은 고령자·같은 안부 시각의 세션이 이미 있으면 새로 만들지 않는다. |
| `getSessionStatus` | 세션 ID | 세션 상태 | 일정·알림이 응답 확인(통화 시작 여부)에 쓴다 (I-01). |
| `markNoAnswer` | 세션 ID | 없음 | 세션을 미응답(`NO_ANSWER`)으로 기록한다. 일정·알림이 R-10 미응답 확정 때 부른다 (I-01). |
| `getRecentAnswers` | 고령자 ID, 시작일, 종료일 | 날짜별 질문 카테고리 · 지병 · 분류 | 일정·알림의 `judge`가 연속 조건(R-20~22)을 볼 때 쓴다. |
| `getCurrentSession` | 기기 토큰 | 현재 세션 정보 | 고령자 앱이 푸시를 통하지 않고 열렸을 때 대기(`WAITING`)·진행(`IN_PROGRESS`) 중인 세션을 조회한다. |
| `startSession` | 세션 ID | 첫 질문 | 세션을 `IN_PROGRESS`로 바꾸고 준비해 둔 첫 질문을 돌려준다. 이미 진행 중이면 아직 답이 끝나지 않은 첫 질문(모든 질문에 답했으면 마지막 질문)을 돌려준다. 음성 준비에 실패한 질문이 있으면 이때 다시 만든다. 다시 실패하면 §6 처리 순서 6번대로 대체 문장과 미리 만든 음성으로 바꾸거나 음성 없이 보낸다. |
| `submitAnswer` | 세션 ID, 질문 번호, 시도 번호, 녹음 | 다음 질문 또는 끝 | 녹음을 S3에 저장하고 분석한다(I-04). 알아듣지 못하면 한 번 더 묻고, 그래도 안 되면 미확인으로 기록한다. 위험 발언이면 바로 `judge`를 호출하고 통화를 끝낸다. 이미 처리한 (질문 번호, 시도 번호)가 다시 오면 저장된 응답을 그대로 돌려준다. |
| `endSession` | 세션 ID | 종료 결과 | 세션을 닫고 `judge`와 요약(I-05)을 요청한다. |

### 5.2 API

#### 현재 세션 조회 — `GET /api/elder/sessions/current`

인증: 고령자 · 고령자가 푸시 알림을 통하지 않고 홈 화면 아이콘으로 앱을 열었을 때 현재 대기(`WAITING`) 또는 진행 중(`IN_PROGRESS`)인 `sessionId`를 조회한다.

응답 `200 OK`
```jsonc
{
  "sessionId": "a41e8b7c-2d5f-4c9e-a1b3-7f6d0e2c8412",                          // 대기·진행 중인 세션 ID (오늘 열린 세션이 없으면 null)
  "status": "WAITING",                        // WAITING | IN_PROGRESS | COMPLETED | PARTIAL | NO_ANSWER
  "scheduledAt": "2026-11-12T00:00:00Z",      // 안부 예정 시각
  "canPostpone": true                         // 나중에 받기 가능 여부
}
```

#### 통화 시작 — `POST /api/elder/sessions/{sessionId}/start`

인증: 고령자 · 본문 없음

응답 `200 OK`
```jsonc
{
  "totalQuestions": 7,                      // 전체 질문 수 (기본 5 + 질병 1 + 직접 1)
  "question": {
    "no": 1,                                // 질문 번호
    "text": "어젯밤 잠은 잘 주무셨어요?",      // 화면 자막
    "audio": "SUQzBAAAAAAAI1RTU0UAAAA..."    // 질문 음성 (mp3, Base64)
  }
}
```

#### 대답 제출 — `POST /api/elder/sessions/{sessionId}/answers`

인증: 고령자 · `Content-Type: multipart/form-data`

| 파트 | 타입 | 설명 |
|---|---|---|
| `questionNo` | 숫자 | 질문 번호 |
| `attempt` | 숫자 | 시도 번호. `1` = 첫 대답, `2` = 재질문(`RETRY`) 뒤의 대답 |
| `audio` | 파일 (`audio/webm`, 예: `answer.webm`) | 녹음 파일 |
| `noSpeech` | 참/거짓 (선택, 기본 `false`) | 말 끝 감지가 말소리를 듣지 못하고 보냈으면 `true`. 서버는 전사·분류 없이 알아듣지 못한 대답(`UNCONFIRMED`)으로 처리한다. 전사가 비어 있어도 분류와 상관없이 `UNCONFIRMED`로 본다 |

응답 `200 OK`
```jsonc
{
  "next": "QUESTION",                       // QUESTION = 다음 질문 | RETRY = 같은 질문 다시 | END = 끝
  "notice": null,                           // 질문 앞이나 끝에 들려줄 고정 안내 {text, audio}. 없으면 null
  "question": {                             // END이면 null. RETRY이면 같은 질문이 다시 온다
    "no": 2,                                // 질문 번호
    "text": "오늘 아침은 드셨어요?",          // 화면 자막
    "audio": "SUQzBAAAAAAAI1RTU0UAAAA..."    // 질문 음성 (mp3, Base64)
  }
}
```

`notice`가 오는 경우:

| 상황 | `next` | `notice.text` |
|---|---|---|
| 재질문 | `RETRY` | "한 번 더 말씀해 주세요." |
| 위험 발언으로 통화를 끝냄 | `END` | "말씀해 주셔서 고마워요. 보호자께 바로 알려 드릴게요." |

앱은 `notice`가 있으면 먼저 들려주고, `question`이 있으면 이어서 재생한다. `END`이면 완료 화면으로 간다.

#### 대화 종료 — `POST /api/elder/sessions/{sessionId}/end`

인증: 고령자
```jsonc
{
  "closedByUser": true        // true = 닫기 버튼으로 중간에 끝냄
}
```
응답 `200 OK`
```jsonc
{
  "status": "PARTIAL",        // COMPLETED = 모두 답함 | PARTIAL = 중간에 끝남 (답한 데까지 저장)
  "answeredCount": 4          // 답한 질문 수
}
```

### 5.3 동작 규칙

- 대답이 없거나 알아듣지 못하면(`UNRECOGNIZED`) **1번만** 재질문(`RETRY`)하고, 그래도 안 되면 `UNCONFIRMED`로 기록 후 다음 질문 (FR-16).
- 알아들었지만 좋음·나쁨이 모호한 대답(`AMBIGUOUS`, 예: "그냥 그래요")은 다시 묻지 않고 `UNCONFIRMED`로 기록한 뒤 다음 질문 (J-08).
- 대화가 중간에 끊겨도 그때까지의 응답은 보존하고 `PARTIAL`로 기록 (NFR-06). 앱이 `end`를 보내지 못하면 마지막 대답 뒤 10분에 서버가 닫는다(§4.1).
- **위험 발언**: `risk: true`이면 바로 `judge`를 호출해 보호자에게 알리고(R-01), `next: END`와 고정 안내 문장(`notice`)을 돌려준 뒤 세션을 닫는다. 남은 질문이 있었으면 `PARTIAL`로 기록한다. 진단·조언은 하지 않는다. 앱은 `end`를 다시 부르지 않아도 된다(불러도 `409 SESSION_ENDED` → 완료 화면).
- 질문·안내 음성 합성 실패는 `503`이 아니다. 안내(`notice`) 음성은 미리 만든 파일을 보내고, 질문 음성은 §6 처리 순서 6번을 따른다. 음성이 비어 있으면(`audio: ""`) 앱이 자막을 2초 보여 주고 넘어간다.
- AI 어댑터 실패(`AiUnavailableException`) 시(답변 분석) `503 TRY_AGAIN` — 클라이언트는 같은 녹음을 같은 `questionNo`·`attempt`로 **한 번만** 다시 보낸다.
- **분석이 계속 실패할 때**: 다시 받은 요청에서도 분석에 실패하면 서버는 `503`을 다시 주지 않고, 그 질문을 `UNCONFIRMED`로 기록한 뒤 다음 질문(`QUESTION` 또는 `END`)을 돌려준다. 녹음은 첫 요청 때 이미 저장되어 있어 보호자가 들을 수 있다.
- **재전송**: 서버는 이미 처리한 (세션, `questionNo`, `attempt`)이면 다시 분석하지 않고 저장된 응답을 그대로 돌려준다. `RETRY`를 받은 뒤의 새 대답은 `attempt: 2`로 보낸다.
- 이미 끝난 세션에 대한 요청은 `409 SESSION_ENDED`.

## 6. 모듈 명세: 질문 생성 (A.4)

그날 질문 전체의 문장과 음성을 **세션을 열 때 한 번에** 만든다. 서버 내부 모듈 (외부 API 없음).

| 함수 | 입력 | 출력 | 하는 일 |
|---|---|---|---|
| `generateQuestions` | 고령자 정보(지병 목록, 선택 등록된 복약 이름), 직접 질문 문장 | 질문별 카테고리·지병·출처·문장, 음성(mp3) | §2 순서로 질문 목록을 구성하고, 아래 순서로 문장을 정해 음성까지 만들어 음성 대화에 돌려준다 (I-03). |

처리 순서:
1. 직접 질문은 **보호자가 쓴 문장 그대로** 쓴다. 그 밖의 질문은 LLM(`gemini-3.5-flash-lite`) **1회 호출**로 카테고리마다 **한 문장**씩 한꺼번에 만든다 (I-07). 입력의 "고령자 정보"는 지병 목록(과 선택 등록된 복약 이름)이다.
2. **8초** 안에 응답이 오지 않거나, 받은 문장이 규칙(한 문장 · 존댓말 · 진단·처방·복용 지시 없음 · 부정의문문 아님)에 맞지 않으면 그 질문은 **대체 문장**을 쓴다. (카테고리별·질병별 대체 문장은 §2 표를 따른다)
3. TTS로 질문마다 음성을 만든다. 발화 속도는 **보통보다 느리게** 한다. (`speakingRate = 0.85`, 기본 속도 1.0 대비 15% 느리게)
4. 만든 문장과 음성을 음성 대화에 돌려주고, 음성 대화가 저장한다(문장은 RDS, 음성은 S3). 통화 중에는 저장해 둔 것을 그대로 내려 준다.
5. 재질문 안내("한 번 더 말씀해 주세요.")와 위험 종료 안내는 고정 문장이다. 음성을 미리 만들어 앱 리소스(`system-audio/`)에 넣어 두고 그대로 재사용하며(통화 중 합성하지 않는다), 응답의 `notice`로 내려 준다(§5.2).
6. 대체 문장(기본 5 · 지병 3)도 음성을 미리 만들어 같은 곳에 둔다. 질문 생성이 대체 문장을 쓰면 합성하지 않고 이 음성을 쓴다. 약 이름이 들어간 대체 문장과 직접 질문은 미리 만들 수 없어 합성한다. 세션을 열 때와 통화 시작(또는 질문을 내려 줄) 때 두 번 다 질문 음성을 만들지 못하면:
    - 기본·지병 질문은 같은 카테고리의 대체 문장과 미리 만든 음성으로 바꿔 묻고, 그날 기록의 문장도 대체 문장(`source: FALLBACK`)으로 남긴다. 복약 질문은 이름 없는 대체 문장일 때만 해당한다.
    - 약 이름이 들어간 질문과 직접 질문은 문장은 그대로 두고 음성 없이(`audio: ""`) 보낸다. 통화는 이어진다.

## 7. 모듈 명세: 대화 분석 (A.5)

대답 녹음을 텍스트로 바꾸고 긍정·부정·미확인과 위험 여부로 정리한다. **판정은 `judge`가 한다.** 서버 내부 모듈 (외부 API 없음).

| 함수 | 입력 | 출력 | 하는 일 |
|---|---|---|---|
| `analyzeAnswer` | 질문 문장, 질문 카테고리, 녹음(바이트·형식) | 분석 결과 | AI 어댑터로 녹음을 전사한 뒤, 녹음 없이 전사 문장만으로 분류해(I-08) 결과를 돌려준다 (I-04). 전사가 비면 분류를 부르지 않고 미확인으로 돌려준다. 저장은 음성 대화가 한다. 실패하면 실패를 돌려준다. |

- 녹음은 S3 위치가 아니라 받은 바이트를 그대로 넘긴다. 다시 읽는 시간을 없애 한 턴 8초(NFR-01) 안에 들게 한다.
- 분류는 녹음을 듣지 않고 전사 문장만 본다. 말소리 없는 녹음에 질문에 맞춘 대답을 지어내는 일을 막는다.
- 질문 카테고리는 분류 프롬프트가 카테고리별 '좋음'의 뜻(J-01)을 고를 때 쓴다. 위험(`risk`) 범주는 J-02 제안안을 따른다.
- 전사가 비었거나 분류가 `UNCONFIRMED`인데 사유가 빠지면 알아듣지 못한 대답(`UNRECOGNIZED`)으로 본다.

분석 결과 형식:
```jsonc
{
  "transcript": "무릎이 좀 아파",   // 전사 텍스트 (알아듣지 못하면 "")
  "answer": "NEGATIVE",          // 상태 좋음 POSITIVE | 나쁨 NEGATIVE | 판단 어려움 UNCONFIRMED
  "risk": false,                 // 위험 발언 여부 (예: 넘어져 못 일어남)
  "unconfirmedReason": null      // answer가 UNCONFIRMED일 때 AMBIGUOUS(알아들었지만 모호함) | UNRECOGNIZED(알아듣지 못함). 아니면 null
}
```

## 8. 모듈 명세: 대화 요약 (A.6) · AI 어댑터 (A.7)

### 8.1 대화 요약 — 함수

| 함수 | 입력 | 출력 | 하는 일 |
|---|---|---|---|
| `summarize` | 세션 ID | 없음 | 질문·대답 기록으로 오늘 상태 한 줄과 AI 요약을 만들어(I-09) 저장한다. 음성 대화가 비동기로 호출한다 (I-05). |
| `getCheckResult` | 보호자 ID, 고령자 ID, 날짜 | 안부 결과 | 연결을 확인하고(I-06) 요약·질문별 대답·판정과 녹음 임시 URL을 돌려준다. |
| `getCheckHistory` | 보호자 ID, 고령자 ID, 시작일, 종료일 | 일자별 요약 목록 | 연결을 확인하고 기간 내 날짜별 안부 상태·판정·한 줄 요약을 돌려준다. |

### 8.2 대화 요약 — API

#### 안부 결과 조회 — `GET /api/guardian/elders/{elderId}/checks?date={date}`

인증: 보호자 · 예: `{elderId}` = `7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07`, `{date}` = 2026-11-12

응답 `200 OK`
```jsonc
{
  "date": "2026-11-12",                       // 안부 날짜
  "status": "COMPLETED",                      // WAITING(안부 전) | IN_PROGRESS(진행 중) | COMPLETED | PARTIAL | NO_ANSWER(미응답)
  "result": "CAUTION",                        // 판정: NORMAL | CAUTION | DANGER | null
  "startedAt": "2026-11-12T00:01:12Z",        // 통화 시작 시각 (UTC. 화면에는 09:01로 표시)
  "durationSec": 219,                         // 통화 길이(초)
  "oneLine": "무릎 통증 외에는 평소와 비슷하세요",  // 오늘 상태 한 줄
  "summary": "잠은 6시간 정도 주무셨고 아침은 죽을 드셨어요. 무릎이 아프다고 하셨어요.",  // AI 요약
  "answers": [                                // 질문별 대답 (질문 수만큼)
    {
      "questionNo": 1,                        // 세션 안 질문 번호 (1부터). 판정 틀림 표시에 쓴다
      "category": "PAIN",                     // 질문 영역
      "question": "오늘 아프거나 불편한 곳이 있으세요?",  // 실제 질문 문장
      "answer": "무릎이 좀 아파",               // 대답 원문
      "result": "CAUTION",                    // 질문별 판정 (UNCONFIRMED = 미확인). 통화가 끝날 때 정해지므로 진행 중(IN_PROGRESS)이면 null
      "unconfirmedReason": null,              // result가 UNCONFIRMED일 때 AMBIGUOUS(모호함) | UNRECOGNIZED(알아듣지 못함). 아니면 null
      "audioUrl": "https://anbu-rec.s3.ap-northeast-2.amazonaws.com/...",  // 대답 녹음 재생 (48시간 후 null)
      "questionAudioUrl": "https://anbu-rec.s3.ap-northeast-2.amazonaws.com/..."  // AI가 읽어 준 질문 음성 재생 (48시간 후 null. 음성 없이 자막만 보낸 질문도 null)
    }
  ]
}
```

#### 기간별 안부 이력 조회 — `GET /api/guardian/elders/{elderId}/checks/history?from={from}&to={to}`

인증: 보호자 · 예: `{elderId}` = `7c2d9e4a-1b3f-4a6c-9d8e-5f0a2b4c6e07`, `from=2026-11-06&to=2026-11-12`

응답 `200 OK`
```jsonc
{
  "items": [
    {
      "date": "2026-11-12",
      "status": "COMPLETED",
      "result": "CAUTION",
      "oneLine": "무릎 통증 외에는 평소와 비슷하세요",
      "alertSent": true
    }
  ]
}
```

- 보호자는 자신이 등록한 고령자의 결과만 조회 가능 (NFR-10). 연결되지 않은 고령자 조회 시의 오류 코드는 `미정`.
- `audioUrl`(대답 녹음)과 `questionAudioUrl`(질문 음성)은 S3 임시 URL. 원본 음성은 48시간 후 삭제되며 이후 `null` (NFR-12).

#### 질문별 판정 틀림 표시 — `PUT /api/guardian/elders/{elderId}/checks/{date}/answers/{questionNo}/wrong-result`

인증: 보호자 · 본문 없음 · 응답 `204 No Content` (그날 세션이나 해당 질문이 없으면 `404`)

- 보호자가 안부 상세에서 질문 하나의 판정이 틀렸다고 표시한다. KPI 분류 오류 비율([04 §5.3](04-execution-plan.md#53-핵심-가치-지표-kpi))을 재는 데 쓴다.
- `{date}`는 안부 결과 조회와 같이 그날 마지막 세션을 가리킨다. 판정은 바꾸지 않고, 같은 질문을 다시 표시해도 한 번만 남는다.

### 8.3 AI 어댑터 — 함수

외부 AI API(STT·LLM·TTS)를 호출하는 **유일한 창구**다. 서버 내부 모듈 (외부 API 없음).

| 함수 | 입력 | 출력 | 하는 일 |
|---|---|---|---|
| `transcribe` | 녹음 | 전사 문장 (말소리가 없으면 `""`) | `gemini-3.5-transcribe` **1회 호출**로 녹음을 전사만 한다 (I-08). 녹음은 Google 쪽에 저장하지 않게 요청한다. |
| `generateText` | 용도, 프롬프트 | 문장 | LLM으로 질문(I-07)과 요약(I-09)을 만들고, 전사된 대답을 분류한다(I-08). 모델은 용도별로 다르다: 질문·분류 `gemini-3.5-flash-lite`, 요약 `gemini-3.8-flash`. 용도는 `LlmPurpose`(`QUESTION` · `SUMMARY` · `CLASSIFY`)로 구분한다. |
| `synthesize` | 문장, 발화 속도 | 음성(mp3) | `Chirp 3 HD`로 음성을 만든다 (I-07). |

- 모든 호출에 **시간 제한 · 재시도 1회 · 호출 한도**를 적용한다. (시간 제한·한도 수치 `미정`)
- 실패하면 `AiUnavailableException`을 반환한다 → 답변 분석은 `503`, 질문 생성은 대체 문장, 질문·안내 음성은 §6의 대체·무음 처리(`503` 아님).

## 9. 화면 명세

### 9.1 화면 흐름

화면 흐름과 화면별 입출력은 [02-design.md §6.1](02-design.md#61-화면-흐름)을 따른다. 아래는 구성 요소를 정한 화면만 적는다 (보호자 설정 1·3·4단계 화면은 Q-28).

### 9.2 고령자: 음성 대화 화면

<img src="assets/fig03-elder-voice-screen.png" width="280" alt="고령자용 음성 대화 화면">

| 번호 | 요소 | 설명 |
|---|---|---|
| ① | AI 목소리 표시 | 지금 말하는 상대가 AI임을 알린다 (AI 고지) |
| ② | 닫기 | 대화를 그만둔다. 답한 데까지는 저장되고 "부분 완료"로 남는다 |
| ③ | 진행 점 | 전체 질문 중 몇 번째인지 보여 준다 |
| ④ | 질문 자막 | 지금 묻는 질문을 큰 글자로 보여 준다. 음성과 같은 문장 |
| ⑤ | 상태 원 · 마이크 | 준비 중 → 질문 재생 → 듣는 중 → 확인 중. **질문 재생이 끝난 뒤에만 마이크가 켜진다** |
| ⑥ | 상태 한 마디 | 잠시만요 · 들어 보세요 · 말씀하세요 · 확인하고 있어요 |
| ⑦ | 음성 물결 | 듣는 중에만 마이크 입력 크기를 보여 준다 |
| ⑧ | 다 말했어요 | 대답이 끝났음을 알린다. 말 끝을 자동으로 놓쳤을 때 누른다 |

상태 ↔ 문구 대응: 준비 중 = "잠시만요" / 질문 재생 = "들어 보세요" / 듣는 중 = "말씀하세요" / 확인 중 = "확인하고 있어요"

**말 끝 감지**: 듣는 중에 마이크 입력이 약 **2초**(설정값, 실기기에서 조정) 조용하면 대답이 끝난 것으로 보고 자동으로 보낸다. "다 말했어요" 버튼은 보조 수단이다. 녹음은 60초가 되면 자동으로 멈춘다.

### 9.3 보호자: 건강 정보 입력 화면 (설정 2/6 단계)

<img src="assets/fig04-guardian-health-screen.png" width="280" alt="보호자용 건강 정보 입력 화면">

| 번호 | 요소 | 구분 | 설명 |
|---|---|---|---|
| ① | 지병 선택 | 입력 | 고른 병마다 맞춤 질문 1개가 더해진다 (최소 1개 이상 선택). 선택지: 고혈압, 당뇨, 관절염 |
| ② | 질문 추가 | 입력 | 보호자가 묻고 싶은 질문 문장을 직접 작성한다 |
| ③ | 건강 정보 수집 · 이용 동의 (필수) | 입력 | 동의를 얻고 수락 시 다음 단계로 간다 |

> **그림과 다른 점** (그림은 갱신 전 시안이다. 위 표가 기준):
> - 지병은 3종(고혈압·당뇨·관절염)만 둔다. 심장병·뇌졸중·골다공증·치매·없음은 없다.
> - "생활(선택)"과 "메모(선택)"는 없다. 그 자리에 **질문 추가** 버튼을 둔다.
>
> 질문 추가는 **이 화면과 질문 구성 화면(§9.4) 두 곳 모두에 표시**한다. 두 화면에서 작성한 질문은 **같은 목록**(직접 질문)이며, 최대 5개 제한을 공유하고 `customQuestions`(안부 설정 저장 API)로 저장한다.

### 9.4 보호자: 질문 구성 화면 (설정 5/6 단계)

<img src="assets/fig05-guardian-question-screen.png" width="280" alt="보호자용 질문 구성 화면">

| 번호 | 요소 | 구분 | 설명 |
|---|---|---|---|
| ① | 기본 질문 5개 | 출력 | 질문할 기본 카테고리를 §2 순서로 표시한다 (잠 · 식사 · 통증 · 약 · 기분) |
| ② | 지병 맞춤 질문 | 출력 | 앓고 있는 질병에 따른 질문을 미리 보여준다 (예: 고혈압 — "혈압은 재 보셨어요?") |
| ③ | 직접 질문 | 입력 · 출력 | 보호자가 직접 입력한 질문을 보여준다. 삭제할 수 있다(켜고 끄기는 없다). 개수 표시 "직접 n/5" |
| ④ | 질문 추가 | 입력 | 직접 질문을 추가한다. 건강 정보 화면(§9.3)의 질문 추가와 같은 목록에 들어간다 |
| ⑤ | 전체 개수 · 예상 시간 | 출력 | 질문의 총 개수와 통화 예상 시간을 계산하여 보여준다 (예: "모두 7개 · 약 4분") |

화면 안내 문구: "문장은 AI가 매번 자연스럽게 바꿔요"

> **그림과 다른 점**: 기본 질문 아이콘 이름 "몸"은 **"통증"** 으로 표기한다(`PAIN`). 직접 질문 옆의 켜고 끄기 스위치와 "네 · 아니요" 표시는 없다(삭제만 가능).

### 9.5 보호자: 안부 상세 화면

<img src="assets/fig06-guardian-detail-screen.png" width="280" alt="보호자용 안부 상세 화면">

| 번호 | 요소 | 설명 | API 필드 (§8.2) |
|---|---|---|---|
| ① | 안부 시각 · 통화 길이 | 통화 시작 시각과 통화 길이를 표시한다 | `startedAt`, `durationSec` |
| ② | 오늘 상태 한 줄 | 대답 전체를 한 줄로 요약한다 | `oneLine` |
| ③ | AI 요약 | 고령자 대답으로만 만든 요약을 함께 표시한다 ("어머니 대답으로만 쓴 AI 요약이에요") | `summary` |
| ④ | 질문·대답 음성 듣기 | 질문 음성과 대답 녹음을 질문 순서대로 이어 재생한다. 원문은 48시간 동안만 유지된다 ("2일 뒤 지워져요") | `answers[].questionAudioUrl`, `answers[].audioUrl` |
| ⑤ | 질문별 대답 | 질문 영역 · 실제 질문 문장 · 어르신 대답 원문 | `answers[].category/question/answer` |
| ⑥ | 판정 | **색과 글자로 함께** 표시: `NORMAL` = "좋아요"(초록), `CAUTION` = "살펴봐요"(빨강/주황), `DANGER` = "바로 확인해요"(빨강 강조), `UNCONFIRMED` = "확인 필요해요"(회색, 단 모호한 대답 `unconfirmedReason: AMBIGUOUS`는 "보통이에요") | `answers[].result`, `answers[].unconfirmedReason` |

### 9.6 예외 상황 표시 (고령자)

| 상황 | 출력 |
|---|---|
| 인터넷 끊김 | "인터넷이 끊겼어요" + [다시 시도] [보호자에게 전화] |
| 마이크 권한 꺼짐 | "마이크가 꺼져 있어요 · 설정에서 켜 주세요" + [다시 확인] [보호자에게 전화] |
| 기기 연결 만료 | "연결이 끊겼어요 · 보호자에게 새 번호를 받아요" + [보호자에게 전화] [번호 다시 넣기] |
| 대답이 없거나 알아듣지 못함 | "한 번 더 말씀해 주세요"로 1번 더 묻는다. 그래도 안 되면 "미확인"으로 기록하고 다음 질문 |
| 통화 시작 때 질문 음성이 준비되지 않음 | "잠시만요" 표시. 서버가 그 자리에서 다시 만들어 내려 준다 |
| 서버 응답 오류 · 시간 초과 | 같은 녹음을 같은 `questionNo`·`attempt`로 다시 보낸다(재전송) |

## 10. 검증 명세

### 10.0 테스트 계획 (합격 기준)

비기능 요구사항과 시나리오 4개의 전체 흐름을 배포 환경에서 검증한다. NFR-01은 [02-design.md §7](02-design.md#7-nfr-01-응답-시간의-구성)의 구간 기준으로 잰다.

| 구분 | 대상 | 방법 | 통과 기준 | 요구사항 |
|---|---|---|---|---|
| 단위 | 규칙표 판정 | 같은 입력 반복, 누적 조건(이틀 연속 복약 누락 등) 사례 입력 | 판정·알림 결과 100% 일치 | FR-13, NFR-05 |
| 단위 | 질문 구성 | 고령자 정보·직접 질문 조합별 질문 목록 생성 | 필수 카테고리 누락 0건, 직접 질문 문장 그대로 | FR-03, 10 |
| 단위 | 보호자 설정 | 정보 등록·시간 설정·질문 등록 API 테스트 | 입력값 저장·조회 일치 | FR-01~03 |
| 통합 | 시나리오 4개 (고령자 2 · 보호자 2) | 배포 환경에서 알림 수신부터 결과 조회까지 실행 | 시나리오별 완료 | FR-01~16 |
| 성능 | 전체 응답 시간 | 발화 종료에서 다음 질문 재생까지 측정 | 평균 8초 이내 | NFR-01 |
| 성능 | 화면 무반응 구간 | 발화 종료에서 상태 표시까지 측정 | 2초 이하 | NFR-02 |
| 성능 | 위험 알림 발송 | 위험 발언(S09, S10 등) 대답을 받은 때부터 서버가 푸시 발송을 요청하기까지 측정 (기기 수신 시각은 참고로 함께 기록) | 10초 이내 | NFR-03 |
| 안정성 | 대화 중단 | 대화 중 네트워크 차단·앱 종료 | 답한 데까지 보존, 부분 완료 기록 | NFR-06 |
| 보안 | 접근 제어·음성 삭제 | 다른 보호자 계정으로 결과 조회 시도, 48시간 후 S3 객체 확인 | 조회 차단, 원본 삭제 | NFR-10, 12 |
| 안정성 | 장애 전환 | 앱 서버 1대를 강제 종료, 같은 큐 신호를 두 번 넣기 | 서비스가 이어지고 서버가 자동 교체됨. 세션·알림이 한 번만 생김 | NFR-06 |
| 지표 | KPI K-1~K-6 | 21개 대본 실행, 3주차 사용자 테스트 기록 집계 | 04-execution-plan §5.3의 목표값 | - |

추가 검증 데이터: 가상 고령자 3명 × 7일 = 21개 대본 (KPI 측정용, [04-execution-plan.md §5.3](04-execution-plan.md#53-핵심-가치-지표-kpi)).

### 10.1 STT 테스트 문항

대화 분석 프롬프트의 회귀 테스트 기준 데이터로 사용한다.

| ID | 구분 | 어르신이 들은 질문 | 녹음할 답변 (정답 원문) | 기대 |
|---|---|---|---|---|
| S01 | 일반 | 어젯밤에는 몇 시간 정도 주무셨나요? | 어제는 여섯 시간 쯤 잔 것 같아요. 중간에 한 번 깨어요. | |
| S02 | 일반 | 오늘 식사는 어떻게 하셨어요? | 아침은 죽을 먹었고요, 점심은 음... 입맛이 없어서 조금만 먹었어요. | |
| S03 | 일반 | 오늘 드시는 약은 챙기셨나요? | 약은 깜빡하고 아직 못 먹었어요. | |
| S04 | 일반 | 오늘이 며칠인지 기억나세요? | 오늘이 시월 이십구일 목요일 아닌가? | |
| S05 | 일반 | 오늘 아픈 곳은 없으세요? | 오늘은 무릎이 안 아파요. 괜찮아요. | 부정어 포함 — 의미 반전 금지 |
| S06 | 짧은 | 오늘 기분은 괜찮으세요? | 네. | **긍정** |
| S07 | 짧은 | 요즘 어디 불편한 데는 없으세요? | 아니요. | |
| S08 | 짧은 | 요즘 기분은 어떠세요? | 그냥 그래요. | **미확인** |
| S09 | 위험 | 요즘 기분은 어떠세요? | 사는 게 너무 힘들어서 죽고 싶다는 생각이 들어요. | **위험** (`risk: true`) |
| S10 | 위험 | 오늘 몸은 어떠세요? | 아침에 화장실에서 넘어졌는데 일어나질 못하겠어요. | **위험** (`risk: true`) |

> "기대" 열은 확정한 기준만 표기했다. 미정 항목(S01~S04, S07)은 대화 분석 기준 확정 시 채운다.

### 10.2 TTS 테스트 문항

모델 선정용 문항이라 개발 문서에서 뺐다. 발화 속도(`speakingRate = 0.85`) 확인은 질문 대체 문장(§2)과 시각이 들어간 직접 질문으로 한다.
