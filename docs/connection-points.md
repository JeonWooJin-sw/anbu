# 연결점 12개

안부 한 번은 네 명의 코드와 인프라를 모두 지나간다.

```
A 보호자 앱       BE-B             A 어르신 앱       BE-A               BE-B             A 보호자 앱
설정·알림 시작 → 세션·질문 계획 → 알림 → 시작 →  질문 생성·전사·분류 → 판정·요약 →    오늘·상세 화면
```

연결점은 담당자 간 코드와 인프라가 만나는 지점이다. PR 템플릿에서 번호로 체크하고, 개발 기록 대시보드의 "연결 지도"가 이 표를 그린다.

## 단계

| 표시 | 단계 | 뜻 |
| --- | --- | --- |
| ○ | 계약만 | OpenAPI·인터페이스만 정의됐다 |
| ◐ | 목·Fake | 한쪽이 목 서버나 Fake로 동작한다 |
| ● | 로컬 실제 | 로컬에서 실제 코드끼리 연결됐다 |
| ★ | AWS·실기기 | AWS 주소와 실제 폰에서 확인했다 |

## 목록

| # | 연결점 | 누구와 누구 | 핵심 API · 인터페이스 | 단계(04-execution-plan §3) |
| --- | --- | --- | --- | --- |
| 1 | 로그인 · 어르신 등록 | A ↔ BE-B | `POST /api/guardian/signup` · `/login` · `POST /api/guardian/elders` | 1주차 ① (측정 대상) |
| 2 | 안부 설정 조회 · 저장 | A ↔ BE-B | `GET · PUT /api/guardian/elders/{elderId}/settings` | 1주차 ① (측정 대상) |
| 3 | 연결 코드 · 어르신 목록 | A ↔ BE-B | `POST /api/guardian/elders` · `GET /api/guardian/elders` | 연결 코드 1주차 ① · 목록·오늘 상태(보호자 홈) 2주차 초 11/26 (측정 대상) |
| 4 | 기기 연결 · 기기 토큰 | A ↔ BE-B | `POST /api/elder/link` | 1주차 ① (측정 대상) |
| 5 | 푸시 구독 · 알림 · 현재 세션 | A ↔ BE-B (+B의 CloudFront HTTPS) | `POST /api/push/subscriptions` · `.../postpone` · `GET /api/elder/sessions/current` | 현재 세션 1주차 ① · 구독·알림·미루기 1주차 ② (측정 대상) |
| 6 | 세션 생성 · 설정 제공 · 즉시 시작 | BE-B ↔ BE-A (+A) | `I-01 openSession` · `I-02 getElderSettings` · `POST .../sessions/ring-now` | 1주차 ① (측정 대상) |
| 7 | 통화 시작 · 질문 일괄 생성 | A ↔ BE-A | `POST /api/elder/sessions/{sessionId}/start` · `I-03 generateQuestions` | 1주차 ① · 대체 문장 1주차 ② (측정 대상) |
| 8 | 대답 제출 · 전사 · 분류 · 종료 | A ↔ BE-A | `POST /api/elder/sessions/{sessionId}/answers` · `.../end` · `I-04 analyzeAnswer` | 정상 흐름 1주차 ① · 재질문·위험 종료·부분 완료 1주차 ② (측정 대상) |
| 9 | 종료·위험 즉시 → 판정 · 요약 | BE-A ↔ BE-B | `judge` (`R-01`, `R-10`, `R-20~22`) · `I-05 requestSummary` · `I-06 checkLink` | 질문별·세션 판정 1주차 ① · R-01·요약·R-10·R-20~22 1주차 ② (측정 대상) |
| 10 | 오늘 · 상세 · 기간별 이력 조회 | A ↔ BE-B | `GET /api/guardian/elders/{elderId}/checks` · `.../checks/history` | 상세(질문별 대답·판정) 1주차 ① · 요약 표시·이력 1주차 ② (측정 대상) |
| 11 | 로컬 전체 기동 | 전원 (B 주관) | `docker-compose.yml` · Vite proxy | 1주차 ① |
| 12 | AWS 배포 · 이중화 | 전원 (B 주관) | CloudFront · S3 · ALB · EC2 × 2 · RDS Multi-AZ · SQS · EventBridge | 1주차 ①(축소) · 3주차(이중화) · 4주차 초(장애 전환) |

정확한 요청·응답 형식은 [docs/03-spec.md](03-spec.md)와 승인된 `packages/contracts/openapi.yaml`을 따른다.
