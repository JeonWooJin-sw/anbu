# 백엔드 — 담당 BE-A · BE-B

Java 21 · Spring Boot 단일 애플리케이션(기능별 모듈) · PostgreSQL · Flyway · Spring Session JDBC.

## 패키지 담당

| 담당 | 패키지 | 하는 일 |
| --- | --- | --- |
| BE-A · AI·대화 | `call` · `dialog` · `generation` · `provider` · `safety` | 통화 시작, 실시간 질문 생성(LLM → 검사 → TTS), 턴 처리(STT → 해석), WAIT/READY, CLARIFY, 안전 확인 |
| BE-B · 데이터·일정 | `guardian` · `elder` · `pairing` · `schedule` · `notification` · `rules` · `summary` | 인증, 등록·연결, 질문 구성, 정시 푸시, 규칙 판정·R-07 알림, 요약, 조회 |

## 규칙

- 모듈끼리는 서비스 인터페이스로만 호출한다.
  - `CallPlanService` (BE-B → BE-A): 통화별 질문 계획
  - `CallEventListener` (BE-A → BE-B): 턴 결과와 통화 종료
- Flyway 파일 이름은 `V{YYYYMMDD}_{순번}__{설명}.sql`로 짓는다. 두 사람이 같은 번호를 만들지 않게 하기 위해서다.
- 외부 AI는 `SttProvider` · `LlmProvider` · `TtsProvider` 뒤에 둔다. **Fake가 기본값**이고, 실제 API는 플래그로 켠다.
- 외부 AI를 호출하는 동안에는 DB 트랜잭션을 잡지 않는다.
- 로그에 대화 원문, 녹음, 토큰, 연락처를 남기지 않는다.

**참고:** 개발기획서 v4 2.3 구조 · 3장 데이터 · 4장 API · 5장 동작
