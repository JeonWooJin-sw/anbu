# 2026-11-27 배포 환경 10단계 — 실제 AI (API 직접 호출)

- 누가: B (전우진) · 기록: Claude Code
- 환경: AWS 축소 구성, `https://di2bi4j8aj2b.cloudfront.net` (서울), 서버 로그 `AI=google 푸시=켬 예약=aws 녹음=s3://anbu-rec-…`
- 릴리스: main `b54f2e9` 백엔드 이미지 + 같은 커밋의 두 앱 화면 (#100 `anbu-aws.sh deploy` · `web`)
- 방법: 화면 없이 API를 순서대로 호출하는 스크립트. 대답 녹음은 Mac 한국어 음성으로 만든 3.6초 문장("네, 아주 잘 지내고 있어요. 밥도 잘 먹었어요.")을 `audio/webm`(Opus)으로 바꿔 모든 질문에 같은 파일로 보냈다
- 기기: 폰 실기기 확인은 아직 (아래 "다음")

## 결과 — 성공 (2회 중 2회째 전체 통과)

| # | 단계 | API | 결과 | 걸린 시간 |
| --- | --- | --- | --- | --- |
| 1 | 보호자 가입 | `POST /api/guardian/signup` | 201 | 0.2초 |
| 2 | 로그인 | `POST /api/guardian/login` | 200, accessToken | 0.2초 |
| 3 | 고령자 등록 | `POST /api/guardian/elders` | 201, 6자리 linkCode | 0.1초 |
| 4 | 안부 설정 저장 | `PUT …/settings` | 200, 질문 8개 | 0.1초 |
| 5 | 폰에 연결 번호 입력 | `POST /api/elder/link` | 200, deviceToken | 0.2초 |
| 6 | 지금 안부 보내기 | `POST …/sessions/ring-now` | 201, `WAITING` | **6.4초** (질문 생성 · 음성 8개) |
| 7 | 통화 시작 | `GET /api/elder/sessions/current` → `POST …/start` | 200, 첫 질문 음성 mp3 13KB | 0.1초 |
| 8 | 질문마다 답변 | `POST …/answers` × 8 | 모두 200, 마지막 `next: END` | 턴당 평균 **1.4초** |
| 9 | 통화 종료 | `POST …/end` | 200, `COMPLETED`, answeredCount 8 | 0.1초 |
| 10 | 보호자 결과 확인 | `GET …/checks?date=` | 200, `result: NORMAL`, 요약 · 한 줄 요약 · 질문별 대답 · 판정 | 0.2초 |

- 질문: LLM이 문장을 만듦(카테고리 SLEEP · MEAL · PAIN · MEDICATION · MOOD · MEMORY + 지병 DISEASE(고혈압) + 직접 질문 CUSTOM 원문 그대로)
- 전사: 8개 모두 대답 문장을 정확히 옮김
- 저장: S3 녹음 버킷에 `recordings/{elderId}/{sessionId}/{n}-{attempt}.webm` · `question-audio/{sessionId}/{n}.mp3` (02-design §5 경로)
- `audioUrl`은 `null` — 녹음 임시 URL은 3주차(F06) 범위라 정상

## 실패 · 발견

| 무엇 | 원인 | 조치 |
| --- | --- | --- |
| 1회째 9단계 `POST …/end` 400 `VALIDATION_FAILED` | 시험 스크립트가 본문 없이 보냄. 계약상 `{"closedByUser": false}` 필수 | 스크립트 수정 후 2회째 통과. 서버 문제 아님 |

## 다음

- 폰 실기기(안드로이드 크롬)로 같은 10단계: 마이크 · 녹음 업로드 · 질문 음성 재생 · 화면 이동
- #89 · #96 머지 후 푸시 알림 · 매일 정시 안부 확인
