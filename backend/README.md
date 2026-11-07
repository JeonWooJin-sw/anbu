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

## 로컬 실행

Java 21과 Docker가 필요하다.

```bash
cd backend
docker compose up -d          # PostgreSQL 17 (PC에 이미 5432가 있으면 ANBU_DB_PORT=5433 docker compose up -d)
./gradlew bootRun             # 5433을 썼다면 DB_URL=jdbc:postgresql://localhost:5433/anbu ./gradlew bootRun
curl localhost:8080/api/v1/actuator/health
./gradlew test                # Testcontainers가 PostgreSQL을 직접 띄운다 (Docker만 켜 두면 된다)
```

- 기본 프로필은 `local`이다. 로그인(G04) 전까지 **테스트 보호자**(`00000000-0000-0000-0000-000000000001`)로 동작한다.
- DB 구조는 Flyway(`src/main/resources/db/migration`)가 만든다. JPA는 검사(`validate`)만 한다.

## 보호자 설정 API (G05 · G06, 연결점 2)

| 메서드 · 경로 | 하는 일 |
| --- | --- |
| `POST /elders` | 등록. `basic` 필수, `conditions` · `medications` · `checkTimes`는 선택 |
| `GET /elders` · `GET /elders/{id}` | 목록 · 상세 (`configNeedsValidation`: 구성 확정이 필요한지) |
| `PATCH /elders/{id}` | `version` 필수. 보낸 묶음만 통째로 바꾼다. 버전이 다르면 409 |
| `POST /elders/{id}/consents` · `DELETE …/consents/{type}` | 보호자 고지 확인(`GUARDIAN_NOTICE`) · 건강 정보 동의(`HEALTH_INFO`) |
| `GET · POST /elders/{id}/fixed-questions` · `PATCH · DELETE …/{qid}` | 고정 질문. 틀은 `YES_NO` · `THREE_LEVEL` · `FREE`, 활성 5개까지 |
| `GET /elders/{id}/question-config` | `preview`(지금 설정) · `active`(확정본) · `needsValidation` |
| `PUT /elders/{id}/question-config` | 지금 설정을 새 ACTIVE 버전으로 확정. 바뀐 게 없으면 그대로 |

오류는 `{error:{code,message,requestId,details}}`. 입력 형식 400, 남의 어르신 404, 버전 충돌 409, 규칙 위반 422.
