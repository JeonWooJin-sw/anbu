# 연결점 12개

> **상태: 초안.** W1 계약 회의에서 MVP 계약 v1과 함께 확정한다.

안부 한 번은 네 명의 코드를 모두 지나간다.

```
B 보호자 앱       BE-B             A 어르신 앱       BE-A               BE-B             B 보호자 앱
지금 안부 보내기 → 통화 생성·푸시 → 알림 → 시작 →  질문 생성·턴 처리 → 판정·요약 →    오늘 화면
```

연결점은 두 사람의 코드가 만나는 지점이다. PR 템플릿에서 번호로 체크하고, 개발 기록 대시보드의 "연결 지도"가 이 표를 그린다.

## 단계

| 표시 | 단계 | 뜻 |
| --- | --- | --- |
| ○ | 계약만 | OpenAPI·인터페이스만 정의됐다 |
| ◐ | 목·Fake | 한쪽이 목 서버나 Fake로 동작한다 |
| ● | 로컬 실제 | 로컬에서 실제 코드끼리 연결됐다 |
| ★ | AWS·실기기 | AWS 주소와 실제 폰에서 확인했다 |

## 목록

| # | 연결점 | 누구와 누구 | 핵심 API · 인터페이스 | MVP 단계 |
| --- | --- | --- | --- | --- |
| 1 | 로그인 · 어르신 등록 | B ↔ BE-B | `POST /auth/register` · `/auth/login` · `POST /elders` | 질문·시간 등록 |
| 2 | 시간 · 질문 구성 설정 | B ↔ BE-B | `GET·PUT /elders/{id}/question-config` | 질문·시간 등록 |
| 3 | 연결 코드 발급 | B ↔ BE-B | `POST /elders/{id}/pairing-codes` | 기기 등록 |
| 4 | 어르신 연결 · 기기 토큰 | A ↔ BE-B | `POST /elder/pair` · `POST /elder/consents` | 기기 등록 |
| 5 | 푸시 구독 · 발송 | A ↔ BE-B (+B의 HTTPS) | `PUT /elder/push-subscription` · PUSH_ALERT 작업 | 알람 + 대화 |
| 6 | 통화 생성 → 질문 계획 | BE-B → BE-A | `CallPlanService` · `POST /elders/{id}/ring-now` | 알람 + 대화 |
| 7 | 질문 생성 WAIT/READY | A ↔ BE-A | `POST /elder/calls/{id}/start` · `GET …/questions/{questionId}` | 알람 + 대화 |
| 8 | 턴 업로드 · STT · 해석 | A ↔ BE-A | `POST /elder/calls/{id}/turns` · `…/end` | 알람 + 대화 |
| 9 | 통화 종료 → 판정 · 요약 | BE-A → BE-B | `CallEventListener` · ANALYZE 작업 | 분석·요약 |
| 10 | 오늘 · 기록 조회 | B ↔ BE-B | `GET /elders/{id}/today` · `GET …/calls/{callId}` | 보호자 결과 |
| 11 | 로컬 전체 기동 | 전원 | `compose.yaml` | — |
| 12 | AWS 배포 | 전원 | EC2 · Caddy · RDS · S3 | — |

정확한 경로와 필드는 개발기획서 v4 4장과 승인된 `packages/contracts/openapi.yaml`을 따른다.
