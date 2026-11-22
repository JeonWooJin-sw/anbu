# 로컬 전체 기동 — 담당 B (전우진)

명령 한 번으로 **PostgreSQL 17 + 백엔드**를 띄운다(연결점 11 · `G01`). 두 앱은 Vite로 따로 띄우고, Vite proxy가 `/api`를 `localhost:8080`으로 보낸다.

```
PC 브라우저 (보호자)  localhost:5173/guardian/ ─┐
폰 크롬 (고령자)      localhost:5174/elder/ ────┤ Vite proxy /api
   └ USB + adb reverse                          ▼
                                    backend :8080 ──▶ postgres :5432
                                    (docker compose)
```

필요한 것: Docker Desktop, Node 20 이상 + pnpm(`corepack enable`), 폰 테스트 시 Android platform-tools(`adb`)

## 1. DB와 백엔드 기동

```bash
cd infra/local
docker compose up -d --build --wait     # 백엔드 상태 확인이 통과하면 끝난다 (첫 실행은 빌드로 몇 분 걸림)
curl localhost:8080/api/actuator/health/liveness   # {"status":"UP"}
```

- `.env`가 없어도 Fake AI로 뜬다. 실제 AI로 확인할 때만 `cp .env.example .env` 후 `ANBU_AI_PROVIDER=google`과 키를 넣는다. **`.env`는 커밋하지 않는다.**
- 백엔드 코드를 바꿨거나 `git pull` 했으면 같은 명령을 다시 실행한다(`--build`가 새로 빌드).
- DB 구조는 백엔드가 뜰 때 Flyway가 만든다.

## 2. 두 앱 기동

레포 루트에서:

```bash
pnpm install
pnpm dev        # 보호자 localhost:5173/guardian/ · 고령자 localhost:5174/elder/
```

## 3. 고령자 폰 연결 (USB)

폰의 개발자 옵션에서 USB 디버깅을 켜고 PC에 연결한다.

```bash
adb devices                      # 기기가 device 로 보이는지
adb reverse tcp:5174 tcp:5174    # 폰의 localhost:5174 → PC의 5174
```

폰 크롬에서 `http://localhost:5174/elder/`를 연다. `localhost`는 보안 출처로 취급되어 HTTPS 없이도 마이크가 동작한다. 백엔드 요청은 Vite proxy가 넘기므로 8080은 따로 열지 않는다. USB를 다시 꽂으면 `adb reverse`를 다시 실행한다.

## 자주 쓰는 명령

| 하려는 것 | 명령 (`infra/local`에서) |
| --- | --- |
| 로그 보기 | `docker compose logs -f backend` |
| 상태 보기 | `docker compose ps` |
| 멈추기 (데이터 유지) | `docker compose down` |
| **초기화** (DB와 녹음·질문 음성 삭제) | `docker compose down -v` |
| DB 직접 보기 | `docker compose exec postgres psql -U anbu anbu` |

## 문제가 생기면

| 증상 | 원인 · 해결 |
| --- | --- |
| `port is already allocated` (5432) | PC에 PostgreSQL이 이미 있다. `.env`에 `ANBU_DB_PORT=5433` |
| `port is already allocated` (8080) | `./gradlew bootRun` 등 다른 백엔드가 떠 있다. 끄고 다시 실행 |
| 백엔드가 꺼짐 · `--wait` 실패 | `docker compose logs backend`. Flyway 마이그레이션 오류면 `down -v`로 DB를 초기화 |
| `.env`에서 DB 비밀번호를 바꿨더니 접속 실패 | PostgreSQL은 처음 만들 때만 비밀번호를 정한다. `down -v` 후 다시 기동 |
| 폰에서 화면이 안 열림 | `adb devices`로 연결 확인 후 `adb reverse tcp:5174 tcp:5174` 다시 실행 |

## 백엔드만 개발할 때

`./gradlew bootRun`으로 백엔드를 직접 띄우고 DB만 쓰려면 `docker compose up -d postgres`. 접속 정보는 기본값(`localhost:5432/anbu`, `anbu`/`anbu`)과 같다.

**참고:** [docs/connection-points.md](../../docs/connection-points.md) 11 · [backend/README.md](../../backend/README.md) · [docs/02-design.md §4.1](../../docs/02-design.md#41-요청-처리-흐름)
