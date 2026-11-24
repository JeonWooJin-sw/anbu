# 백엔드 — 담당 BE-A · BE-B

Java 21 · Spring Boot 단일 애플리케이션(6개 기능 모듈 + AI 어댑터) · PostgreSQL · Flyway.

## 모듈 담당

| 담당 | 모듈 | 하는 일 |
| --- | --- | --- |
| BE-A (백엔드 1 · 강민성) | 음성 대화 · 질문 생성 · 대화 분석 · AI 어댑터 · 대화 요약(생성) | 세션 진행(`start` · `answers` · `end`), 세션을 열 때 질문 일괄 생성·대체 문장(LLM 1회 호출 8초 제한 + TTS), 1회 호출 전사·분류, S3 녹음 저장, 세션 종료 뒤 요약 생성(`summarize`, `gemini-3.8-flash`, 비동기 I-05) |
| BE-B (백엔드 2 · 심아현) | 계정 관리 · 일정·알림 · 대화 요약(조회) | 보호자 인증, 고령자 등록·설정·6자리 연결, EventBridge/SQS 스케줄·미루기·재알림, 규칙 판정(`judge` · `R-01`, `R-10`, `R-20~22`), 요약·48시간 임시 URL 조회 |

## 모듈 공간

각자 자기 패키지 안에서만 구현한다. 패키지 아래 구조는 아래 "모듈 안 구성"을 따른다.

| 패키지 (`com.anbu.*`) | 모듈 | 담당 |
| --- | --- | --- |
| `account` | 계정 관리 | BE-B |
| `schedule` | 일정·알림 | BE-B |
| `dialog` | 음성 대화 | BE-A |
| `question` | 질문 생성 | BE-A |
| `analysis` | 대화 분석 | BE-A |
| `summary` | 대화 요약 | BE-A(생성 `summary.generation`) · BE-B(조회 `summary.query`) |
| `aiadapter` | AI 어댑터 | BE-A |
| `common` | 오류 형식, Clock 등 공통 코드 | 함께 |

### 모듈 안 구성

1. 다른 모듈은 그 모듈의 `api` 패키지(`<모듈>/api/`)만 사용한다. `api`에는 인터페이스와 입출력 record만 둔다. Repository, Entity, 내부 클래스는 직접 쓰지 않는다. 어기면 `./gradlew test`의 `ModuleBoundaryTest`가 실패한다.
2. 모듈 안은 작을 때는 평평하게 두고, 파일이 대략 8~10개를 넘으면 **기능별** 하위 패키지로 나눈다(예: `dialog/session/` · `dialog/turn/`, `account/auth/` · `account/elder/`). 계층별(`controller/` · `service/`)로 나누지 않는다.
3. HTTP 요청·응답 타입은 컨트롤러 옆 `XxxDtos`(record 모음 클래스)에 둔다.
4. 다른 모듈에 내주는 인터페이스 이름은 `XxxApi`로 짓는다. 기존 이름(`AnswerAnalyzer`, `QuestionGenerator`, `*Provider`)은 그대로 두고 새 모듈부터 적용한다.

- 테스트는 같은 패키지 이름으로 `src/test/java`에 둔다.
- 마이그레이션은 `src/main/resources/db/migration/{모듈}/`에 둔다. 예: `db/migration/dialog/`

## 규칙

- 모듈끼리는 [02-design.md §5](../docs/02-design.md#5-앱-서버-모듈-구조)의 내부 인터페이스(`I-01`~`I-09`)로만 호출한다.
- Flyway 파일 이름은 `V{YYYYMMDD}_{순번}__{설명}.sql`로 짓는다. 같은 날짜의 순번은 BE-A가 홀수, BE-B가 짝수를 쓴다.
- 외부 AI(`gemini-3.5-flash-lite`, `gemini-3.8-flash`, `Chirp 3 HD`)는 `aiadapter` (`SttProvider` · `LlmProvider` · `TtsProvider`) 뒤에서만 부른다. **Fake가 기본값**이고, 실제 API는 플래그로 켠다.
- 외부 AI 호출 중에는 DB 트랜잭션을 잡지 않는다.
- 현재 시각은 직접 호출하지 않고 주입한 `Clock`을 쓰며, 로그에 대화 원문·녹음·토큰·연락처를 남기지 않는다.

**참고:** [docs/02-design.md §5](../docs/02-design.md#5-앱-서버-모듈-구조) · [docs/03-spec.md §3~§8](../docs/03-spec.md)

## 로컬 실행

Java 21과 Docker가 필요하다.

```bash
cd backend
docker compose up -d          # PostgreSQL 17 (PC에 이미 5432가 있으면 ANBU_DB_PORT=5433 docker compose up -d)
./gradlew bootRun             # 5433을 썼다면 DB_URL=jdbc:postgresql://localhost:5433/anbu ./gradlew bootRun
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun   # 로그인 없이(Authorization 헤더 없이) 개발용 테스트 보호자로 보호자 API를 부를 때
curl localhost:8080/api/actuator/health
./gradlew test                # Testcontainers가 PostgreSQL을 직접 띄운다 (Docker만 켜 두면 된다)
```

- 질문 음성은 `ANBU_STORAGE_DIR` 폴더 아래 `question-audio/{sessionId}/{no}.mp3`에 저장한다. 비우면 `build/storage`(`bootRun`·테스트에서는 `backend/build/storage`).

## Docker 이미지

로컬과 AWS에서 같은 이미지를 쓴다. 접속 정보는 환경 변수 `DB_URL` · `DB_USERNAME` · `DB_PASSWORD`로 넘긴다.

```bash
cd backend
docker compose up -d
docker build -t anbu-backend .
docker run --rm -p 8080:8080 -e DB_URL=jdbc:postgresql://host.docker.internal:5432/anbu anbu-backend
curl localhost:8080/api/actuator/health
```

- DB 구조는 Flyway(`src/main/resources/db/migration`)가 만든다. JPA는 검사(`validate`)만 한다.
- 테이블과 API는 각 담당의 기능 PR에서 추가한다.
