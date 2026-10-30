# 1. 한 턴 음성 왕복 (목 서버) · 명세

- 상태: **초안 · 백엔드 확인 요청** — 3.9의 BE-A 확인 의견은 새 PR로 반영한다. PoC는 main에서 실행한다(`poc/one-turn/README.md`)
- 작성: @JeonWooJin-sw · 날짜: 2026-10-30 · 리뷰: BE-A (연결점 8 반대편)
- 범위: 중간 MVP P0 · 목표 G19 ([중간 개발기획서](../dev-plan-midterm.md) 4절 "11/1 한 턴 명세" · 6.0 · 8절)
- 근거: 개발기획서 v4 4.1 · 4.4 · 4.5 · 7.4 · 연결점 8

## 1. 목표

녹음 → 서버 송신 → 응답 수신 → 음성 재생 한 턴을 목 서버로 왕복한다. 모델이 선정되면 백엔드가 **내 코드를 고치지 않고** 바로 한 턴 종합 테스트를 할 수 있게 한다.

- 방법 1: 백엔드가 이 명세대로 자기 서버(언어 무관)를 만들고, 클라이언트를 `?server=http://localhost:8080`처럼 그 주소로 붙인다.
- 방법 2: 목 서버의 `processor.mjs` 파일 하나만 바꿔 실제 STT · LLM · TTS를 부른다.

어느 방법이든 응답의 `providers`를 실제 업체 · 모델 이름으로 채워야 한다(3.4). 그래야 화면에서 실제 연결로 보이고, 진짜로 연결됐는지 화면만 보고 확인할 수 있다.

이 문서는 그 한 턴의 API 명세다. 실제 STT · LLM · TTS 호출은 백엔드 몫이고 여기서 만들지 않는다.

## 2. 이렇게 만든다

PoC 코드는 다음 PR에서 `poc/one-turn/`에 올린다.

- **client/**: `index.html`과 JS로 만들고 빌드 없이 동작한다. 서버 주소는 `?server=`로 받고, 없으면 같은 출처(목 서버가 클라이언트도 서빙)를 쓴다.
  - 녹음: `MediaRecorder.isTypeSupported`로 `audio/webm;codecs=opus` → `audio/mp4` 순으로 고른다. 60초가 되면 자동으로 정지하고, 0.5초 미만은 보내지 않는다.
  - 상태: 대기 → 녹음 중 → 전송 중 → 재생 중 → 대기. 전송 중과 재생 중에는 마이크를 끈다(반이중).
  - 재생: 첫 탭에서 Audio 요소 하나를 활성화해 재사용한다(iOS 자동재생 제약 대비).
  - 화면: transcript, reply.text, timings, 보낸 mime · 크기를 보여 주고, 오류 코드마다 다른 안내를 보여 준다.
  - 진짜 · 가짜 구분: 값마다 출처(브라우저 측정 · 서버 실제 · 목)를 글자 배지로 붙이고, 맨 위에 모드(목 · 일부 실제 · 실제)를 표시한다. 보낸 녹음과 `received`를 비교해 입력이 제대로 도착했는지 보여 준다.
- **mock-server/**: Node 20 표준 라이브러리만 쓴다(`npm install` 불필요).
  - `server.mjs`: 라우팅, CORS, 클라이언트 서빙, 입력 검사(3.3), 응답 음성 제공(`audioUrl`).
  - `processor.mjs`: 한 턴 처리를 맡는다. 입력은 `{ audio(bytes), mimeType, meta }`이고 출력은 `{ transcript, reply: { text, audio: { bytes, mimeType } }, timings, providers, received }`이다. 응답 음성은 `server.mjs`가 메모리에 잠시 두고 `audioUrl`을 만든다. 지금은 고정 문장과 코드로 만든 짧은 WAV 신호음을 돌려주고, `providers`는 모두 `"mock"`, `received`는 실제로 받은 값이다.
  - 로그에는 크기 · mime · 처리 시간만 남긴다. 받은 음성과 transcript는 로그나 파일로 남기지 않는다.

## 3. 다른 사람과의 약속 — 한 턴 API (PoC)

### 3.1 요청 — `POST /poc/turns`

`multipart/form-data`로 보내고 인증은 없다(로컬 PoC). 필드는 두 개다.

| 필드 | 형식 | 내용 |
| --- | --- | --- |
| `meta` | 텍스트(JSON 문자열) | 아래 표. 서버는 이 파트의 Content-Type에 기대지 않는다 |
| `audio` | 파일 | 녹음 원본. 파트 Content-Type = `meta.mimeType`. 파일 이름(`turn.webm` · `turn.m4a`)은 참고용이다 |

| meta 키 | 타입 | 내용 |
| --- | --- | --- |
| `turnId` | UUID 문자열 | 클라이언트가 녹음마다 만든다. 재전송 멱등용(3.5) |
| `mimeType` | 문자열 | `MediaRecorder.mimeType` 그대로. 예: `audio/webm;codecs=opus` |
| `durationMs` | 정수 | 녹음 시작부터 정지까지 걸린 시간(클라이언트 측정). VAD 발화 길이가 아니다 |
| `recordedAt` | 문자열 | 녹음 시작 시각. ISO 8601 UTC(`Z`) |

**요청 예시** — `meta` 값:

```json
{"turnId":"3f1c9a52-7d4e-4b8a-9c1e-2a6b5d8f0e17","mimeType":"audio/webm;codecs=opus","durationMs":3200,"recordedAt":"2026-10-30T12:34:56.789Z"}
```

curl로 보낼 때(`meta`는 세미콜론이 있어 `--form-string`을 쓴다):

```bash
curl -s http://localhost:8000/poc/turns \
  --form-string 'meta={"turnId":"3f1c9a52-7d4e-4b8a-9c1e-2a6b5d8f0e17","mimeType":"audio/wav","durationMs":2000,"recordedAt":"2026-10-30T12:34:56.789Z"}' \
  -F 'audio=@test.wav;type=audio/wav'
```

### 3.2 송신 음성 포맷 — 브라우저 녹음 그대로

| 브라우저 | 보내는 형식 | 서버 |
| --- | --- | --- |
| 크롬 · 안드로이드 | `audio/webm;codecs=opus` | **필수.** 그대로 받거나 변환한다 |
| iOS · 맥 사파리 | `audio/mp4` (AAC) | **필수.** 그대로 받거나 변환한다 |
| curl 테스트 | `audio/wav` (PCM) | 선택. v4 4.5의 기본 형식이라 받아 두면 테스트가 쉽다 |

- 클라이언트는 변환하지 않는다. STT가 원하는 형식(예: WAV 16kHz mono)으로 바꾸는 일은 서버가 한다.
- 서버는 `;` 앞의 기본 타입(`audio/webm`, `audio/mp4`)으로 형식을 판단한다.

### 3.3 한도

| 항목 | 값 | 넘으면 |
| --- | --- | --- |
| 최소 길이 | 0.5초 (`durationMs` ≥ 500), 0바이트 불가 | `AUDIO_TOO_SHORT` |
| 최대 길이 | 60초 (v4 4.5와 같음). 20초가 지나면 화면에 표시만 한다. 클라이언트는 60초에 자동 정지하고, 서버는 측정 오차를 감안해 61,000ms 초과만 거절한다 | `AUDIO_TOO_LONG` |
| 최대 크기 | 2MB (v4 4.5와 같음. 60초 압축 녹음은 보통 이보다 작다) | `AUDIO_TOO_LONG` |

서버는 `meta.durationMs`로 먼저 검사하고, 디코딩한 실제 길이로 다시 검사해도 된다.

### 3.4 응답 — `200 OK`, `application/json`

| 키 | 내용 |
| --- | --- |
| `turnId` | 요청의 turnId 그대로 |
| `transcript` | 인식한 글자 |
| `reply.text` | 응답 문장. 질문 문장 규칙을 따른다(존댓말, 한 번에 하나, 진단 · 처방 · 복용 지시 금지, 부정의문문 금지) |
| `reply.audioUrl` | 응답 음성 주소(아래). 절대 URL이나 서버 기준 경로 |
| `timings` | `sttMs` · `llmMs` · `ttsMs` · `totalMs` (정수, ms) |
| `providers` | 단계별 처리 주체 `{ stt, llm, tts }`. 목이면 `"mock"`, 실제면 `"<업체>:<모델>"` (예: `"openai:gpt-4o-mini-transcribe"`) |
| `received` | 서버가 실제로 받은 음성 `{ bytes, mimeType, durationMs }` |
| `requestId` | 서버가 만든 요청 ID (v4 4.1) |

- **`timings`는 백엔드의 한 턴 지연 종합 테스트용이다.** `totalMs`는 서버가 요청을 받은 때부터 응답을 만든 때까지의 실제 시간이다(변환 · 대기 포함, 세 값의 합이 아님). STT+LLM 통합형(중간기획서 6.0)이면 `sttMs`는 `null`이고 `llmMs`에 STT가 포함된다. 음성 내려받기 시간은 포함하지 않고, 클라이언트가 따로 잰다.
- **`providers`는 실제로 연결됐는지 화면에서 확인하는 용도다.** `"mock"`이면 목, 그 밖의 값은 실제 처리로 본다. `processor.mjs`를 교체하거나 자기 서버를 만들면 **반드시 실제 업체 · 모델 이름으로 채운다.** 통합형이면 `stt`와 `llm`에 같은 이름을 쓴다. 목 서버는 processor가 값을 주지 않은 단계를 `"unknown"`으로 내보내고, 화면은 "미표시"로 보여 준다.
- **`received`는 입력이 제대로 도착했는지 확인하는 용도다.** `bytes` · `mimeType`은 받은 파일 파트 그대로, `durationMs`는 서버가 디코딩해 잰 길이다(재지 않으면 `null`, 목 서버는 WAV만 잰다). 클라이언트는 보낸 크기 · 형식 · 길이와 비교한다.
- **응답 음성은 `audioUrl`로 준다(base64 아님).** 이유는 세 가지다.
  1. 최종 계약(v4 4.4)이 READY 응답에서 `audioUrl`을 쓴다. 나중에 흡수할 때 클라이언트 재생 코드가 그대로 간다.
  2. v4 3.5가 TTS 결과를 mp3 객체로 저장하고 읽기 URL을 주는 구조다.
  3. JSON이 작게 유지된다(base64는 약 33% 커지고 파싱 뒤에야 재생할 수 있다). 대신 GET이 한 번 더 생기며, 이 시간은 클라이언트가 따로 잰다.
- `audioUrl`이 경로(`/poc/...`)이면 클라이언트는 페이지 주소가 아니라 **서버 주소 기준**으로 푼다(`new URL(audioUrl, server)`). 응답 후 최소 10분간 받을 수 있어야 한다.
- **수신 음성 포맷:** `audio/mpeg`(mp3)를 권장하고 `audio/wav`도 허용한다. 클라이언트는 둘 다 재생한다. GET 응답의 Content-Type을 정확히 준다.

**응답 예시:**

```json
{
  "turnId": "3f1c9a52-7d4e-4b8a-9c1e-2a6b5d8f0e17",
  "transcript": "어젯밤에는 잘 잤어요.",
  "reply": {
    "text": "잘 주무셨다니 다행이에요. 오늘 아침 식사는 하셨어요?",
    "audioUrl": "/poc/turns/3f1c9a52-7d4e-4b8a-9c1e-2a6b5d8f0e17/audio"
  },
  "timings": { "sttMs": 820, "llmMs": 1450, "ttsMs": 610, "totalMs": 2950 },
  "providers": { "stt": "mock", "llm": "mock", "tts": "mock" },
  "received": { "bytes": 59904, "mimeType": "audio/webm;codecs=opus", "durationMs": 3184 },
  "requestId": "b7d2e9f0-4a1c-4e8b-8f3d-6c5a2b1e9d04"
}
```

### 3.5 재전송 · 시간 초과

- 같은 `turnId`를 다시 보내면 서버는 다시 처리하지 않고 **처음 성공 응답을 그대로** 돌려준다(최소 10분간 보관). 처리 중이면 그 처리가 끝난 뒤 같은 결과를 준다. 오류 응답은 보관하지 않는다.
- 서버 처리 기한은 16초다(v4 7.4: 답변 해석 6초 + 다음 질문 10초). 넘으면 `TIMEOUT`을 준다.
- 클라이언트 대기 기한은 20초다(전송 여유 포함). 넘으면 요청을 취소하고 `TIMEOUT`과 같은 안내를 보여 준다.

### 3.6 오류 — v4 4.1 모양 + `retryable`

```json
{ "error": { "code": "…", "message": "…", "retryable": false, "requestId": "…", "details": {} } }
```

| code | HTTP | retryable | 언제 | 클라이언트 안내 |
| --- | --- | --- | --- | --- |
| `AUDIO_TOO_SHORT` | 422 | false | 0.5초 미만 · 0바이트 | 조금 더 길게 말씀해 주세요 |
| `AUDIO_TOO_LONG` | 413 | false | 61,000ms 초과 · 2MB 초과 | 조금 짧게 다시 말씀해 주세요 |
| `AUDIO_UNSUPPORTED_FORMAT` | 415 | false | 3.2에 없는 형식 | 이 기기의 녹음 형식을 서버가 받지 못했어요 (개발자 확인) |
| `INVALID_REQUEST` | 400 | false | `audio` · `meta` 누락, meta JSON 오류 | 요청 형식 오류 (개발자 확인) |
| `TIMEOUT` | 504 | true | 서버 16초 초과 (클라이언트 20초 초과도 같은 안내) | 응답이 늦어지고 있어요 + 다시 보내기 버튼 |
| `INTERNAL_ERROR` | 500 (외부 AI 일시 장애면 503) | true | 그 밖의 서버 실패, STT · LLM · TTS 실패 | 잠시 문제가 생겼어요 + 다시 보내기 버튼 |

- `retryable: true`면 클라이언트가 **같은 녹음 · 같은 turnId**로 다시 보낼 수 있다. `false`면 다시 녹음하거나 코드를 고쳐야 한다.
- `message`는 개발자용이다. 화면 안내 문구는 클라이언트가 `code`를 보고 정한다.
- `details.stage`(`convert` · `stt` · `llm` · `tts`)는 선택이다. `details`에 transcript나 음성 내용을 넣지 않는다.

**오류 예시:**

```json
{
  "error": {
    "code": "AUDIO_TOO_SHORT",
    "message": "audio shorter than 500ms",
    "retryable": false,
    "requestId": "c41e8a7b-2d5f-4c9e-a1b3-7f6d0e2c8a95",
    "details": { "durationMs": 320, "minMs": 500 }
  }
}
```

### 3.7 CORS

`?server=`로 다른 출처에 붙이면 서버가 클라이언트 출처를 허용해야 한다(`Access-Control-Allow-Origin`). 클라이언트는 커스텀 헤더를 보내지 않으므로 multipart POST에 preflight가 생기지 않는다. 페이지가 https이고 서버가 http이면 브라우저가 막는다.

### 3.8 최종 계약(v4 4.4 턴 계약, WAIT/READY 폴링)과의 관계

이 PoC는 **한 턴 동기 응답**이다. 통화 · 질문 계획 없이 한 턴 지연만 재기 위한 것이고, 나중에 계약 v1(`packages/contracts`)에 흡수한다.

| PoC (`/poc/turns`) | 최종 (v4 4.3 · 4.4) | 흡수할 때 |
| --- | --- | --- |
| `POST /poc/turns`, 인증 없음 | `POST /api/v1/elder/calls/{id}/turns`, Device 토큰 | 경로 · 인증 교체 |
| meta: turnId · mimeType · durationMs · recordedAt | meta: turnId · seq · questionId · speechMs · noSpeech · clientTiming | seq · questionId 추가, durationMs ↔ speechMs 정리 |
| 음성: 브라우저 원본(webm · mp4) | 4.5: WAV 16kHz mono | PoC 결과로 계약 v1에서 다시 정한다 |
| 응답에 다음 문장과 음성이 바로 온다 | 해석 결과(result · choice · polarity) + `next.action`. 준비 중이면 `WAIT` → `questions/{id}` 폴링 → `READY`의 `next.text` · `next.audioUrl` | `reply` → READY의 `next`. 재생 · 반이중 코드는 그대로 쓰고 폴링만 추가 |
| `transcript` · `timings` · `providers` · `received`를 응답에 넣음 | 응답에 없음 | 응답에서 빼고 서버 기록 · 측정으로 옮기는 것을 추천(`providers`는 v4 7.1의 providerId · modelId 기록) |
| 오류에 `retryable` | 4.1: code · message · requestId · details | 계약 v1에서 넣을지 정한다 |

### 3.9 백엔드 확인 요청

- [ ] 송신 형식: webm/opus와 mp4/aac를 그대로 받을지, 서버에서 변환할지. 선정한 STT가 받는 형식은 무엇인지
- [ ] 한도 0.5초 / 60초(서버 61,000ms) / 2MB가 STT 1회 제한과 맞는지
- [ ] 응답 음성: TTS 출력이 mp3인지, wav를 그대로 보내도 되는지
- [ ] `audioUrl`: 서버 경로로 줄지 임시 URL로 줄지, 10분 유효가 가능한지
- [ ] `timings`: 분리형 · 통합형에서 각 값을 어떻게 채울지, `totalMs`의 기준점
- [ ] 기한: 서버 16초 · 클라이언트 20초 초안이 PoC 측정값과 맞는지
- [ ] 오류 코드 6개 · HTTP 상태 · `retryable` 값
- [ ] 같은 `turnId` 재전송에 같은 결과를 돌려주는지(멱등)
- [ ] `?server=`로 붙일 때 CORS 허용
- [ ] `providers`: processor를 교체하면 단계별 실제 업체 · 모델 이름으로 채우는지(`"mock"`이면 화면에 목으로 보인다)
- [ ] `received`: 받은 bytes · mimeType을 그대로, durationMs를 디코딩한 길이로 채울 수 있는지
- [ ] 받은 음성 · transcript를 로그 · 파일에 남기지 않는지(크기 · mime · timings만)

## 4. 기획서와 다른 점

1. **송신 형식이 브라우저 원본(webm/opus, mp4/aac)이다.** v4 4.5는 WAV mono PCM16 16kHz다. 중간기획서 4절(9주차 회의)이 "서버가 둘 다 받거나 변환한다"는 전제를 정했다. 클라이언트 WAV 인코딩을 만들기 전에 PoC로 서버 변환 비용부터 본다. 계약 v1에서 다시 정한다.
2. **경로가 `/poc/turns`이고 동기 응답이며 callId · questionId · 인증이 없다.** v4 4.3 · 4.4와 다르다. 통화 생성 · 질문 계획(G10 · G11) 없이 한 턴만 시험하기 위해서다. 3.8대로 흡수한다.
3. **오류에 `retryable`을 더했고 응답에 `transcript` · `timings` · `providers` · `received`를 넣었다.** v4 4.1 · 4.4에는 없다. 재전송 판단, PoC 측정, 실제 연결 · 입력 도착 확인용이다.

## 5. 완료 기준

- [ ] 이 명세를 BE-A가 확인했다(3.9 답 반영)
- [ ] 크롬(webm/opus): 녹음 → 목 서버 → 신호음 재생, 화면에 transcript · reply · timings 표시
- [ ] 사파리(mp4/aac): 같은 흐름
- [ ] `?server=`로 다른 주소의 서버에 붙는다
- [ ] 오류 코드별 안내가 다르게 나온다
- [ ] 화면에서 실제 값과 목 값이 글자 배지로 구분되고, 서버가 같은 녹음을 받았는지 보인다
- [ ] 받은 음성 · transcript가 로그 · 파일에 남지 않는다

## 6. 확인 방법

- 명세: BE-A 리뷰. 목 서버가 생기면 3.1의 curl 예시로 호출한다.
- PoC: 목 서버를 띄우고 `http://localhost:8000`을 크롬과 맥 사파리로 연다. `?server=`는 클라이언트와 서버를 서로 다른 포트에 띄워 확인한다.
- 아이폰 실기기는 HTTPS가 있어야 마이크가 켜진다(`localhost`가 아닌 http 주소는 보안 컨텍스트가 아니다). 11/1에는 맥 사파리로 mp4 경로를 확인하고, 아이폰은 HTTPS 환경이 생기면 확인한다.
