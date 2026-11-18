# 한 턴 음성 왕복 PoC (G19)

녹음 → 서버 송신 → 응답 수신 → 음성 재생 한 턴을 목 서버로 왕복한다. 모델이 선정되면 백엔드가 이 코드를 고치지 않고 바로 한 턴 종합 테스트를 할 수 있게 하는 것이 목적이다. 화면에서 **실제로 처리된 값과 목(가짜) 값이 구분**되므로, 실제 모델이 연결됐는지 화면만 보고 확인할 수 있다.

- PoC 전용 경로 `POST /poc/turns`를 쓴다. 서비스 API는 [docs/03-spec.md §5.2](../../docs/03-spec.md#52-api)와 `packages/contracts/openapi.yaml`을 따른다.
- 앱(`apps/elder-pwa`)과 분리된 실험 코드다. 계약 v1이 나오면 `client/api.js`만 바꿔 앱으로 옮긴다.

```
poc/one-turn/
├─ client/                 빌드 없이 동작하는 ES 모듈 (외부 폰트 · 라이브러리 · CDN 없음)
│  ├─ index.html           화면 · 스타일 (라이트 · 다크 자동)
│  ├─ app.js               상태(대기 → 녹음 중 → 전송 중 → 재생 중 / 오류) · 출처 배지 · 입력 레벨 · 재생 진행
│  ├─ api.js               서버 호출은 이 파일에만 있다 (서버 주소 · 응답 모양 → 화면용 모양)
│  ├─ recorder.js          녹음 (webm/opus → mp4 순, 60초 자동 정지, 입력 레벨)
│  └─ player.js            재생 (Audio 요소 하나를 첫 탭에서 활성화해 재사용)
└─ mock-server/            Node 20 이상, 표준 라이브러리만 사용 (npm install 불필요)
   ├─ server.mjs           라우팅 · CORS · 클라이언트 서빙 · 입력 검사 · 멱등 · 응답 음성 제공
   └─ processor.mjs        한 턴 처리 — 실제 모델은 이 파일만 바꿔 끼운다
```

## 실행

```bash
node poc/one-turn/mock-server/server.mjs
# → http://localhost:8000 을 크롬 · 맥 사파리로 연다
```

| 환경 변수 | 기본값 | 쓰임 |
| --- | --- | --- |
| `PORT` | `8000` | 서버 포트 |
| `MOCK_STAGE_MS` | `300` | 목 처리의 단계(STT · LLM · TTS)마다 기다리는 시간. `6000`이면 16초 기한을 넘겨 `TIMEOUT`을 시험한다 |

| 주소 옵션 | 쓰임 |
| --- | --- |
| `?server=http://localhost:8080` | 다른 서버에 붙인다(출처만 준다). 없으면 같은 출처 |
| `?mime=webm` · `?mime=mp4` | 녹음 형식을 강제한다(테스트용). 지원하지 않으면 화면에 안내가 뜬다 |
| `?theme=light` · `?theme=dark` | 라이트 · 다크를 강제한다. 없으면 기기 설정을 따른다 |

- 목 서버는 고정 transcript · 응답 문장과 코드로 만든 신호음(띵동) WAV를 돌려준다. `providers`는 모두 `"mock"`, `received`는 실제로 받은 값이다(길이는 WAV만 잰다).
- 로그에는 상태 코드 · mime · 크기 · 처리 시간만 남긴다. 받은 음성과 transcript는 로그나 파일로 남기지 않는다.
- 성공 응답과 응답 음성은 메모리에 10분 보관한다(같은 turnId 재전송용). 서버를 끄면 사라진다.
- 아이폰 실기기는 HTTPS가 있어야 마이크가 켜진다(`localhost`가 아닌 http 주소는 보안 컨텍스트가 아니다). 11/1 범위에서는 맥 사파리로 mp4 경로를 확인한다.

curl로 한 턴 보내기(`meta`는 세미콜론이 있을 수 있어 `--form-string`을 쓴다):

```bash
curl -s http://localhost:8000/poc/turns \
  --form-string 'meta={"turnId":"3f1c9a52-7d4e-4b8a-9c1e-2a6b5d8f0e17","mimeType":"audio/wav","durationMs":2000,"recordedAt":"2026-10-30T12:34:56.789Z"}' \
  -F 'audio=@test.wav;type=audio/wav'
```

## 화면 읽는 법 — 진짜 · 가짜 구분

| 표시 | 뜻 |
| --- | --- |
| 맨 위 모드 | **목 모드**(모든 단계가 `"mock"`) · **일부 실제 연결**(어떤 단계만 실제) · **실제 연결**(STT · LLM · TTS 모두 실제) · **미표시**(서버가 `providers`를 안 줌) |
| `브라우저 측정` 배지 | 브라우저가 직접 잰 값: 녹음 형식 · 크기 · 길이 · 왕복 시간 · 음성 시작까지 |
| `서버 측정` 배지 | 서버가 잰 값: 서버 전체 시간 · 서버가 받은 녹음 |
| `서버 실제` · `목 (가짜)` · `미표시` 배지 | `providers` 기준. STT는 인식한 말 · STT 시간, LLM은 응답 문장 · LLM 시간, TTS는 응답 음성 · TTS 시간에 붙는다. 실제면 아래에 업체 · 모델 이름이 보인다 |
| 서버 도착 | 보낸 크기 · 형식(· 서버가 잰 길이)과 `received`가 같으면 "서버가 같은 녹음을 받았어요 ✓", 다르면 무엇이 다른지 경고 |
| 내 녹음 다시 듣기 | 방금 녹음을 브라우저에서 바로 재생한다. 서버로 다시 보내지 않는다(녹음 자체가 됐는지 확인용) |

## 백엔드가 끼우는 방법

어느 방법이든 응답의 **`providers`를 실제 업체 · 모델 이름으로 채워야 한다**(예: `"openai:gpt-4o-mini-transcribe"`). `"mock"`이면 화면에 목으로, 빠뜨리면 미표시로 보인다.

### 방법 1 — 내 서버에 클라이언트를 붙인다 (언어 무관)

명세대로 `POST /poc/turns`를 만든 뒤, 목 서버가 서빙하는 클라이언트를 그 주소로 붙인다.

```
http://localhost:8000/?server=http://localhost:8080
```

- `?server=`에는 출처(스킴 · 호스트 · 포트)만 준다. 응답의 `audioUrl`이 경로면 클라이언트가 이 서버 기준으로 푼다.
- 응답에 `providers` · `received`를 넣는다(명세 3.4). `received`가 없으면 "서버 도착"이 확인되지 않는다.
- 서버는 CORS로 `http://localhost:8000`을 허용해야 한다(명세 3.7). 클라이언트는 커스텀 헤더를 보내지 않는다.
- 사파리에서 재생하려면 응답 음성 GET이 `Range` 요청(206)을 지원하는 것이 안전하다.

### 방법 2 — `processor.mjs`만 바꾼다

`server.mjs`가 입력 검사 · 멱등 · 시간 초과(16초) · 응답 음성 제공 · 오류 응답을 맡는다. `processor.mjs`의 `processTurn` 하나만 실제 호출로 바꾸면 된다.

```js
export async function processTurn({ audio, mimeType, meta, signal }) {
  // audio: Uint8Array(녹음 원본), mimeType: 받은 파일 파트의 형식, signal: 16초가 지나면 abort — 외부 호출에 넘긴다
  return {
    transcript: "…",
    reply: { text: "…", audio: { bytes: mp3Bytes, mimeType: "audio/mpeg" } }, // 또는 reply.audioUrl
    timings: { sttMs, llmMs, ttsMs }, // totalMs는 server.mjs가 잰다. 통합형이면 sttMs: null
    providers: { stt: "openai:gpt-4o-mini-transcribe", llm: "<업체>:<모델>", tts: "<업체>:<모델>" }, // 반드시 실제 이름
    received: { bytes: audio.length, mimeType, durationMs: decodedMs }, // 디코딩한 길이, 못 재면 null
  };
}
```

- 실패하면 Error를 던진다. `err.code`에 명세 3.6의 코드를 넣으면 그 오류로, 없으면 `INTERNAL_ERROR`로 나간다. `err.stage`는 `details.stage`로, `err.status = 503`은 외부 AI 일시 장애로 나간다.
- `INTERNAL_ERROR`의 원래 메시지는 응답 · 로그에 내보내지 않는다(음성 내용이 섞일 수 있어서).
- API 키는 환경 변수로 읽고 커밋하지 않는다.

## 명세와 다르거나 PoC에서 단순화한 것

- `NETWORK_ERROR`는 클라이언트 전용 코드다(서버에 닿지 못함). 서버 응답 코드가 아니다.
- 같은 turnId로 **다른 내용**을 보내도 처음 응답을 돌려준다. v4 4.1은 409인데, 계약 v1에서 정한다.
- 목 서버는 `audio/wav`도 받는다(curl 테스트용, 명세 3.2의 선택 형식).
- 크롬의 `?mime=mp4`는 `audio/mp4;codecs=opus`(mp4 안에 opus)다. 사파리의 mp4/AAC 경로는 사파리에서 따로 확인해야 한다.

## 브라우저 테스트 체크리스트

크롬과 맥 사파리에서 각각 확인한다. 결과는 PR "확인 방법 · 증거"에 적는다.

| 확인 | 크롬 | 사파리 |
| --- | --- | --- |
| 첫 녹음에서 마이크 권한을 묻는다 | | |
| 상태 칩이 대기 → 녹음 중 → 전송 중 → 재생 중 → 대기로 바뀐다 | | |
| 녹음 중에 입력 레벨 막대가 소리에 맞춰 움직이고, 녹음 버튼이 둥근 사각형(정지)으로 바뀐다 | | |
| 재생 중에 응답 음성 진행 막대가 보인다 | | |
| "보낸 녹음"이 크롬 `audio/webm;codecs=opus`, 사파리 `audio/mp4` | | |
| 신호음(띵동)이 들린다 | | |
| 맨 위가 "목 모드 — 응답은 고정 문장이에요"이고, 인식한 말 · 응답 문장 · 응답 음성 · STT/LLM/TTS 시간에 `목 (가짜)` 배지가 붙는다 | | |
| 형식 · 크기 · 길이 · 왕복 · 음성 시작까지에 `브라우저 측정` 배지가 붙는다 | | |
| "서버가 같은 녹음을 받았어요 ✓"가 나오고 받은 값의 크기 · 형식이 보낸 값과 같다 | | |
| "내 녹음 다시 듣기"로 방금 녹음이 들리고, 서버 로그에 새 요청이 찍히지 않는다 | | |
| `?mime=mp4`(크롬): 지원하면 "녹음 형식 고정: audio/mp4"와 `audio/mp4;codecs=opus`로 한 턴이 된다. 지원하지 않으면 안내가 뜬다 | | |
| `?mime=webm`(사파리): 지원하지 않으면 "이 브라우저는 … 지원하지 않아요" 안내가 뜬다 | | |
| 0.5초 안에 정지하면 "조금 더 길게 말씀해 주세요" 배너가 나오고 서버로 보내지 않는다(서버 로그 없음) | | |
| 20초가 지나면 "20초가 지났어요"가 보인다 | | |
| 60초가 되면 자동 정지하고 전송된다 | | |
| 응답 음성이 자동재생 차단 없이 재생된다(첫 턴과 두 번째 턴 모두) | | |
| `MOCK_STAGE_MS=6000`으로 띄우면 16초 뒤 오류 배너 "응답이 늦어지고 있어요" + 다시 보내기 · 다시 녹음. 다시 보내면 Network 탭의 `meta.turnId`가 같다 | | |
| 서버를 끄고 보내면 "서버에 연결하지 못했어요" + 다시 보내기 | | |
| 서버 두 개(`PORT=8001`)를 띄우고 `http://localhost:8001/?server=http://localhost:8000`으로 열면 8000 서버 로그에 요청이 찍힌다 | | |
| 마이크 권한을 거부하면 "마이크 권한을 허용해 주세요" | | |
| 기기를 다크 모드로 바꾸면(또는 `?theme=dark`) 화면이 다크로 바뀐다 | | |
| 휴대폰 폭(개발자 도구 375px)에서 가로 스크롤 없이 보인다 | | |
| 움직임 줄이기를 켜면 애니메이션이 멈추고 입력 레벨은 막대 하나로 보인다 | | |
| 서버 로그에 mime · 크기 · 시간만 있고 인식 문장이 없다 | | |
