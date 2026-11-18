# 백엔드 — 담당 BE-A · BE-B

Java 21 · Spring Boot 단일 애플리케이션(6개 기능 모듈 + AI 어댑터) · PostgreSQL · Flyway.

## 모듈 담당

| 담당 | 모듈 | 하는 일 |
| --- | --- | --- |
| BE-A (백엔드 1 · 강민성) | 음성 대화 · 질문 생성 · 대화 분석 · AI 어댑터 · 대화 요약(생성) | 세션 진행(`start` · `answers` · `end`), 세션을 열 때 질문 일괄 생성·대체 문장(LLM 1회 호출 8초 제한 + TTS), 1회 호출 전사·분류, S3 녹음 저장, 세션 종료 뒤 요약 생성(`summarize`, `gemini-3.8-flash`, 비동기 I-05) |
| BE-B (백엔드 2 · 심아현) | 계정 관리 · 일정·알림 · 대화 요약(조회) | 보호자 인증, 고령자 등록·설정·6자리 연결, EventBridge/SQS 스케줄·미루기·재알림, 규칙 판정(`judge` · `R-01`, `R-10`, `R-20~22`), 요약·48시간 임시 URL 조회 |

## 규칙

- 모듈끼리는 [02-design.md §5](../docs/02-design.md#5-앱-서버-모듈-구조)의 내부 인터페이스(`I-01`~`I-09`)로만 호출한다.
- Flyway 파일 이름은 `V{YYYYMMDD}_{순번}__{설명}.sql`로 짓는다. 두 사람이 같은 번호를 만들지 않게 하기 위해서다.
- 외부 AI(`gemini-3.5-flash-lite`, `gemini-3.8-flash`, `Chirp 3 HD`)는 `ai-adapter` (`SttProvider` · `LlmProvider` · `TtsProvider`) 뒤에서만 부른다. **Fake가 기본값**이고, 실제 API는 플래그로 켠다.
- 외부 AI 호출 중에는 DB 트랜잭션을 잡지 않는다.
- 현재 시각은 직접 호출하지 않고 주입한 `Clock`을 쓰며, 로그에 대화 원문·녹음·토큰·연락처를 남기지 않는다.

**참고:** [docs/02-design.md §5](../docs/02-design.md#5-앱-서버-모듈-구조) · [docs/03-spec.md §3~§8](../docs/03-spec.md)
