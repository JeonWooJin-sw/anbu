# 고령자 음성 안부 확인 서비스 개발기획서 v4 — 회의 확정·실시간 생성·AWS 배포안

> 최초 작성: 2026-10-03 · 회의 결정 반영: 2026-10-04 · 상태: 확정된 제품 방향을 반영한 구현 명세 초안
> 현재 개발 기준: 이 v4와 안부_팀원용_요약본.md. 로컬 개발·AWS 배포 일정과 4명 구성을 유지한다.
> 이번 확정: ① 모호한 대답 → 후속 확인 1회 → 여전히 모호하면 CHECK_REQUIRED ② 매 통화 6개 카테고리 각각 1개 + 등록 질병별 핵심 질문 + 보호자 직접 입력 고정 질문, 나머지 문장은 통화 중 LLM 생성·검사·TTS.
> 기존 설정 시점 일괄 생성·보호자 전체 검토·TTS 준비 방식은 부록 F에 기록만 보관한다. 현재 구현·자동 전환 대상이 아니다. 실제 코드·PoC·배포 완료를 뜻하지 않는다.

목차: 0 기준·회의 확정 / 1 범위·완료 / 2 구조·스택 / 3 설정·통화별 질문·데이터 / 4 API·WAIT 계약 / 5 질문 생성·대화·판정 / 6 화면 / 7 외부 AI·지연·비용 / 8 보안 / 9 검증 / 10 로컬·AWS 운영 / 11 담당·일정 / 12 AI 개발 규칙 / 13 결정·평가 / 부록 A~E 기준 자산 / 부록 F 사전 생성 보관안 / 변경 기록.

## 0. 문서의 기준과 현재 상태

### 0.1 사용자와 확인한 사실

- 총 4명이다. 프론트 2명, 백엔드 2명이며 별도 전담 리드는 없다. 실제 이름과 역할 연결은 팀 회의에서 정한다.
- 선호 스택은 프론트 React·TypeScript·CSS·Vite, 백엔드 Java·Spring이다. 필요한 라이브러리와 외부 서비스를 추가할 수 있다.
- AWS Learner Lab을 제공받고 학생당 $50가 있다. 외부 AI API 비용은 팀이 별도로 부담한다. 계정별 잔액을 합산한 $200를 한 계정에서 사용할 수 있다고 가정하지 않는다. 로컬 개발을 중심으로 하고 실제 배포 검증·역할 테스트·발표 세션에 랩을 사용한다. 사용자가 제공한 랩 운영 조건은 세션 4시간·세션 종료 시 EC2 정지·RDS 계속 과금·$50 예산 소진 시 계정/리소스 삭제 위험이다. 이 조건을 비용·운영의 기본 가정으로 적용하고 실제 랩 안내/콘솔에서 종료·예산 처리 정책과 자격 증명 만료를 확인한다. 계정 삭제를 일반 AWS 계정 전체의 공통 정책으로 표현하지 않는다.
- 실제 어르신·보호자에게 서비스하지 않는다. 팀원이 가상의 어르신·보호자 역할로 테스트한다. 사용자 연령에 맞는 사용성을 실제로 검증했다는 주장은 하지 않는다.
- 저렴하거나 무료인 API로 먼저 시험하고 품질이 부족하면 상위 모델·업체로 바꿀 수 있다. 유료 선택도 허용하지만 예산과 선정 근거를 기록한다.
- 목표는 최종 발표에서 완성된 프로그램을 시연하는 것이다. 24시간 상시 운영, 실제 가족 2주 시범, 1만 명 서비스는 이번 목표에 포함하지 않는다. 이번 안에서는 발표와 지정된 팀 테스트 시간의 AWS 가동을 완료 조건으로 추가한다.
- `risk-lab` 코드는 제품 구현의 기준·의존성·이관 대상으로 사용하지 않는다.

### 0.2 과제 요구와 프로젝트 선택의 구분

| 구분 | 내용 | 근거와 처리 |
| --- | --- | --- |
| 명시된 과제 요구 | 자유주제, Cloud Architecting 필수, CF·AI 선택, 고객집착 반영 | 사용자가 제공한 교수 공지 |
| 확인한 평가 기준 | 목표·요구사항 15, 접근방법 10, 개발환경 10, 아키텍처 15, 기본 명세 10, 현재 상태 10, 향후 계획 10, 업무 분담 10, 일정 10 | spec 평가표. 최종 구현 평가 전체와 동일하다고 단정하지 않음 |
| 제출 양식 요구 | 입출력·모듈 간 통신·모듈 명세, 인프라·소프트웨어 아키텍처 | 보고서와 PPT 양식 |
| 이번 배포안의 선택 | 로컬 개발 + 실제 AWS 서비스·휴대폰 시연, Spring Security·RDS PostgreSQL·비공개 S3 | 사용자 요청의 배포 기준 비교안. 실제 배포를 이 안의 완료 조건으로 설정 |
| 아직 확인되지 않은 요구 | 실제 배포 의무, 특정 AWS 서비스 의무, 상시 운영, 최종 채점 방식 | 확인되면 결정 기록과 영향받는 절을 갱신 |

배포 여부와 별개로 CA 평가에 필요한 설계·시연·보고서 수준을 교수에게 확인해야 한다. 확인 전에는 과제 충족이 확정됐다고 발표하지 않는다. VPC·ALB·ASG·RDS를 교수의 필수 서비스라고 적지 않는다. 목표 설계에 표시하는 서비스는 고객 요구와 설계 이유를 설명한다. CA는 서비스 개수가 아니라 접근 제어, 데이터 저장, 장애·재시도, 비용, 확장 방법을 함께 설명하는 방향으로 준비한다.

### 0.3 문서와 계약의 우선순위

1. 사용자가 확정한 2026-10-04 회의 결정과 후속 답변(M-01~M-03).
2. 이 개발기획서 v4와 같은 기준의 팀원용 요약본.
3. 승인된 OpenAPI·JSON Schema·DB migration·관찰 항목·대답 틀·규칙 파일: 구현의 정확한 계약.
4. 제품기획서 v2와 이전 개발안: 위 결정과 충돌하지 않는 기능 의미·참고 자료.

이번 변경은 사용자 승인으로 확정했으므로 구현자가 이전 제품 문서의 사전 생성·일반 UNKNOWN 비승격 정책을 다시 선택하지 않는다. 충돌 범위는 질문 생성 시점, 전체 질문 세트 검토/활성화, 매 통화 카테고리 구성, 질병 추가 핵심, 보호자 고정, 모호한 답변 최종 알림, 이에 종속된 저장/API/예산/테스트다. 제품기획서·v1·v2·v2.1·리서치·아키텍처 설명서·런북은 이번 수정 대상이 아니며 보존한다. 기존 규칙표 예제 코드도 설명용 이전 자산이며 이번 R-07을 구현한 코드로 간주하지 않는다. 현재 구현은 이 v4와 승인된 계약에 맞춰 별도로 작성/검증한다. 런북의 인프라 시작/정지 절차는 사용할 수 있으나 그 안의 옛 파일명/앱 흐름보다 이 v4의 기능 계약을 우선한다.

| 결정 | 확정 내용 | 구현 경계 |
| --- | --- | --- |
| M-01 | 모호 → 후속 확인 → 여전히 모호하면 CHECK_REQUIRED | 구조화 결과 UNKNOWN과 알림 CHECK_REQUIRED를 함께 저장, R-07. 기술 장애는 별도 원인 처리 |
| M-02 | 매 통화 6영역 각각 1개, 질병별 핵심과 보호자 입력 고정 추가, 동적 질문은 그때 LLM 생성 | 7개 고정 상한/인지 주1회/설정 때 전체 생성·승인 계약 폐기, 질문 문장과 음성을 통화 중 준비 |
| M-03 | 사전 질문 생성·TTS 방식은 기록만 보관 | 부록 F. 기능/API/테스트/개발 작업에 포함하지 않으며 전환 시 별도 결정 |

팀이 추가로 정할 것은 모델·비용 상한·세부 관찰 항목·성능 수치 등이다. 확정된 M-01/M-02/M-03을 다시 미정 Q 항목으로 돌리지 않는다.

### 0.4 이 배포안의 기본 구현안

정규 통화의 첫 알림 때(수동/테스트는 첫 시작 때) 설정 버전과 질문 요구사항을 스냅샷으로 고정한다. 서버가 다음 관찰 항목을 정하고 LLM이 한 질문을 생성→검사→TTS→DB 저장→어르신에게 전달한다. 보호자 고정 문장은 입력 원문을 유지하며 같은 음성은 캐시할 수 있다. 다음 질문 생성 대기는 WAIT로 응답하고 별도 조회한다. 전체 질문지를 설정 때 생성하지 않는다.

로컬 개발은 Compose PostgreSQL/Spring·두 localhost PWA·Vite proxy·LocalObjectStorage로 진행한다. Android 폰 개발 시험은 Chrome 개발 플래그를 기본으로 하고 iOS 확인이 꼭 필요할 때만 mkcert를 선택한다. AWS 기본 배포는 EC2 1대에서 Caddy HTTPS proxy·두 PWA 빌드·Spring 컨테이너를 실행하고, 데이터는 비공개 Single-AZ RDS PostgreSQL과 비공개 S3에 저장한다. 보호자 인증은 기존 Spring Security + Spring Session JDBC이며 Cognito로 바꾸지 않는다. `/elder/`, `/guardian/`, `/api/v1/`은 같은 공인 HTTPS 도메인을 쓴다. 스케줄·알림·요약은 같은 PostgreSQL jobs/워커를 사용하며 SQS 전환은 하지 않는다.

10/9~10/25 기능 개발·통합 시험은 로컬에서 진행한다. 10/13~10/20 중 하루만 P-06 찔러보기 배포로 EC2/DDNS/TLS·private RDS·private S3·랩 권한과 비용을 확인하고, 종료 때 RDS와 테스트 객체를 삭제해10월에는 RDS를 보유하지 않는다. 11/2~11/8에 로컬 최소 흐름을 실제 AWS로 배포한다. 기본안이 비용/권한 검증을 통과하지 못하면 10.7의 EC2 내부 PostgreSQL + EBS 축소안을 팀에서 선택하고 문서·그림·복구 계획을 함께 변경한다. 축소안도 실제 AWS 배포이며 RDS 사용 완료라고 주장하지 않는다.

AI·음성 API와 Web Push는 인터넷을 사용한다. AWS 시연은 휴대폰과 개발 PC가 같은 망에 있을 필요가 없고 개발 PC를 꺼도 서비스가 동작해야 한다. 랩/EC2를 끈 상태에서 동작을 약속하지 않는다. 로컬 성공·AWS 성공·랩 미검증을 구분한다. 이 문서 작성은 리소스 생성·외부 공개·지출 실행을 의미하지 않는다.

### 0.5 읽는 순서

모두 0~2장, 11~13장을 먼저 읽는다. 프론트는 4·5·6장, 백엔드는 3·4·5·7·8·10장을 중심으로 본다. AI에게 기능을 맡길 때는 12장의 작업 규칙과 해당 기능의 수용 기준을 함께 제공한다.

## 1. 범위와 완료 기준

### 1.1 프로젝트 목표

보호자가 안부 시간과 질문을 설정하고, 어르신 역할 사용자가 음성으로 응답하면, 구조화된 기록과 확인이 필요한 상황을 보호자 역할 사용자에게 전달한다. 프로그램 완성은 화면이 있는 상태가 아니라 정상·실패·중단 시나리오가 동일한 데이터 계약으로 동작하는 상태를 뜻한다.

### 1.2 최종 구현 범위

P0는 먼저 끝까지 연결할 핵심 기능, P1은 제품기획서의 완성 목표다. 현재 목표는 P0+P1이지만 10/31 이전에도 1.3의 축소 후보를 검토한다. 실제 삭제·축소는 제품 범위 변경으로 합의하고 기록한다. 안전·권한·저장 일관성은 기능 수를 줄여도 생략하지 않는다.

| ID | 기능 | 순서 | 주 담당 | 수용 기준 |
| --- | --- | --- | --- | --- |
| F-01 | 보호자 로그인·프로필 | P0 | 백엔드 B / 프론트 B | 가입·로그인·만료·로그아웃, 타인 접근 차단 |
| F-02 | 어르신 등록·건강·생활·복약·동의 | P0 | 백엔드 B / 프론트 B | 검증 오류와 동의 기록, 수정·삭제 가능 |
| F-03 | 안부 시간·6영역·등록 질병 요구사항 설정 | P0 | 백엔드 B / 프론트 B | 매 통화 기본 6개+질병 핵심+고정의 계획·시간·프로필 버전 검증 |
| F-04 | 통화 중 한 질문 LLM 생성·검사 | P0→P1 | 백엔드 A | 서버 지정 항목·보기·고정 조건 준수, 실제 생성→검사→TTS, 잘못된 문장 전달0 |
| F-05 | 보호자 직접 입력 고정 질문 | P0→P1 | 프론트 B / 백엔드 A·B | 가칭 메뉴, 문장/틀 검사·매 통화 포함·원문/버전 보존, 한도 초과 명시 오류 |
| F-06 | 실시간 TTS·음성 준비·캐시 | P0→P1 | 백엔드 A | 질문별 음성 준비 뒤 ASK, WAIT·기한·재개 처리, 시스템/동일 고정 음성 캐시 |
| F-07 | 어르신 기기 연결·권한·AI 안내·테스트 | P0 | 프론트 A / 백엔드 B | 연결 코드 만료·재사용 차단, 테스트 완료 |
| F-08 | 통화별 질문 요구사항 계획 | P0→P1 | 백엔드 B | 기본 6개 각각1+질병별1+보호자고정 모두 포함, 문장 생성과 구분, 임의 누락 없음 |
| F-09 | 정시 푸시·재알림·나중에 받기 | P0→P1 | 백엔드 B / 프론트 A | 서버 실행 중 실기기 도착, 연기·상한 처리 |
| F-10 | 질문 재생·녹음·STT | P0 | 프론트 A / 백엔드 A | 녹음·전사·대답 저장이 실제 API로 연결 |
| F-11 | 위험 표현과 안전 확인 | P1 | 백엔드 A / 프론트 A | 현재·과거·부정·타인 구분, 확인·무응답 처리 |
| F-12 | 보기 사전·LLM 구조화·모호 최종 처리 | P0→P1 | 백엔드 A | 허용 보기 저장, CLARIFY 1회 후 미해결 R-07 CHECK_REQUIRED |
| F-13 | 모호 후속 확인·일반 후속 질문 | P1 | 백엔드 A / 프론트 A | 같은 항목 CLARIFY 최대 1회, 선택적 증상 후속2회 별도, R-07과 안전 우선 |
| F-14 | 턴 저장·중단·이어서 하기 | P1 | 백엔드 A / 프론트 A | 같은 요청 재전송으로 중복 저장·진행 없음 |
| F-15 | 즉시 모호/안전 알림 연동·통화 뒤 추세/요약 | P1 | 백엔드 B | R-07은 턴 커밋 즉시, 일일 추세/요약은 종료 후, 근거/중복/대체 검사 |
| F-16 | 보호자 확인 필요·주의 알림·반응 | P1 | 백엔드 B / 프론트 B | 앱 기록·푸시 상태 분리, 확인 반응 저장 |
| F-17 | 보호자 오늘 상태 | P0 | 프론트 B / 백엔드 B | 예정·진행·완료·미응답·부분 완료 표현 |
| F-18 | 과거 기록·대화·녹음 재생 | P1 | 프론트 B / 백엔드 B | 권한·기간 조회, 녹음 만료 처리 |
| F-19 | 미응답·늦은 응답 | P1 | 백엔드 B | 재알림 뒤 판정, 늦은 완료 시 해결 기록 |

계정 탈퇴, 어르신 삭제, 동의 철회, 기본 오류·빈 화면은 관련 기능의 완료 기준에 포함한다. 별도 분석 웹앱과 ETL은 필수 기능에서 제외한다. 지표는 애플리케이션 로그·DB 집계·평가 보고서로 먼저 제공한다.

### 1.3 확장과 비범위

Phase 2는 버튼 보조 입력, 전체 과거 대화를 기억하는 장기 대화, 장기 변화 그래프, 자동 빈도 조정, 다중 보호자 초대 화면이다. 현재 통화의 검증된 이전 대답과 최근 악화 재확인용 구조화 사실은 실시간 생성 입력에 포함할 수 있으나 전체 과거 녹음을 자동 검색하거나 새 장기 기억 기능을 만들지 않는다. 데이터는 여러 보호자 연결을 지원할 수 있지만 초대·소유권 이전 UI는 기본 최종 범위에 넣지 않는다. 단일 소유자는 탈퇴 때 자신의 어르신 데이터를 함께 삭제한다.

의료 진단·처방·복약 변경 조언·선별 도구 점수·IoT 낙상 감지는 만들지 않는다. 실제 긴급 구조 서비스에 자동 발신하지 않는다. 발표 테스트의 전화번호는 팀 테스트 번호로 제한하고 실제 상담 번호에 테스트 전화를 걸지 않는다.

### 1.3.1 사전에 표시하는 축소 후보

| 후보 | 축소할 수 있는 부분 | 유지해야 하는 핵심 |
| --- | --- | --- |
| 질문 개인화 | 말투·관계 호칭 다양성·선택적 후속 종류 | 통화 중 LLM 생성·검사·TTS, 매 통화 기본 6개+질병 핵심+고정 |
| 보호자 고정 편집 | 고급 보기 편집·추천 UX | 직접 입력·검사·문장 보존·매 통화 포함 |
| 기록 UI | 월간 달력·고급 통계 | 실제 문장·대답·판정 근거·녹음 만료 조회 |
| 고급 운영 | 별도 분석 콘솔·자동 모델 전환·ALB/ASG/SQS/CloudFront/Cognito | 같은 코드의 로컬/AWS·상태·오류·재시도·사용량 보고 |

10/25 최소 흐름 미완료나 2주 연속 통합 지연 시 범위를 검토한다. M-01/M-02를 축소 후보에 넣지 않는다. 사전 생성 방식으로 바꾸는 것은 단순 범위 축소가 아니라 별도 결정이며 부록 F만 보관한다.

### 1.4 품질 목표와 측정

| 항목 | 목표 | 측정 조건 |
| --- | --- | --- |
| 기본 사용자 흐름 | 등록→연결→알림→실시간 질문/음성→대답→보호자 조회 | 10/25 1항목 기술 왕복, 10/30 기본 6개+질병+고정 완전 구성, 11/8 AWS 재검증 |
| 대답 이해 | 미사용 평가 문장 정확도 90% 이상 | 최소 100문장, 조정용·평가용 분리 |
| 위험 표현 | 지정된 현재 위험 평가 사례 놓침 0 | 시험 세트에 대한 조건, 현실 전체 안전 보장 아님 |
| JSON 오류 | 잘못된 출력의 DB 반영 0 | 잘못된 출력 자체 횟수와 재시도도 별도 기록 |
| 규칙 | 기대 결과 100% 일치 | 정상·결측·연속·회복·재발 포함 |
| 응답 지연 | 질문 생성 포함 말 끝 판단→다음 질문 음성 p95 8초 목표(구현 초안) | STT·이해·계획·큐·LLM 생성·검사·TTS·전송 모두 포함, 최소100턴. 이전2초 목표는 폐기 |
| 체감 대기 | 실제 발화 종료→다음 질문 소리·WAIT 시간을 별도 측정 | 수신/처리 표시 p95 2초 목표는 다음 음성 완성 보장이 아님, VAD 포함 |
| 정시 알림 | 서버 가동 중 예정+60초 내 푸시 발송 목표 | 수신·표시 확인율은 따로 계산 |
| 안전 확인 후 전달 | 결과 확정→발송 30초 내 목표 | 외부 푸시 장애는 실패로 기록 |
| 연결 끊김 안전 처리 | 안전 질문 시작+60초 초기 기한, 다시 질문할 때 1회 연장(최대 시작+90초), 만료 후 15초 내 작업 생성 목표 | 5초 DB 폴링, 서버 가동 중 조건 |
| 결과·요약 | 완료 후 결과 10초·요약 30초 내 목표 | 워커 대기시간 포함, 템플릿 대체 포함 |
| 길이·끊김 | 일반 통화3분 목표를 재측정, 필수 질문 수에 따른 실제 길이 공개 | 6+질병+고정, CLARIFY·후속·생성 대기 포함. 3분을 위해 필수 누락/발화 절단하지 않음 |
| 데이터 격리 | 타인의 모든 조회·변경 차단 | ID 변경·녹음 URL 발급·기기 폐기 테스트 |
| 배포 완료 | 실제 AWS 주소에서 전체 핵심 기능 성공 | 11/2~8 실제배포·11/12 중간시연, PC 종료·모바일 데이터·DB/S3/세션/실제 API 증거 |
| 복구 | 이전 앱 릴리스 복귀와 DB 백업 복원 1회 시험 | 11/30~12/6 복원시험, 복구 시간·손실 범위 실측, 목표 RTO/RPO는 Q-15 |
| 최종 안정성 | AWS 핵심 발표 시나리오 3회 연속 성공 | 동일 릴리스, 정상·실패·복구 사례 |

목표는 검증 전 보장값이 아니다. 목표 미달은 원인·현재 값·개선 계획을 보고한다. 구간별 p95를 더해 전체 p95라고 보고하지 않는다.

## 2. 아키텍처와 기술 스택

### 2.1 선택 이유와 대안

백엔드는 기능 모듈로 나눈 하나의 Spring Boot 앱으로 시작한다. 두 백엔드 담당자가 Java·같은 계약·같은 PostgreSQL을 사용한다. 외부 AI API 연동을 위해 Python 서비스를 추가해야 하는 구조로 만들지 않는다. 향후 팀이 Python 전용 기능을 선택하면 별도 어댑터·작업 경계와 추가 관리 비용을 합의하며, Python 사용 여부를 현재 확인된 팀 합의로 꾸며 적지 않는다.

| 방식 | 장점 | 부담 | 결정 |
| --- | --- | --- | --- |
| PC Spring + PostgreSQL + 로컬 폴더 | 팀 선호 스택·비용·디버깅 | PC 기동·네트워크·인증서 관리 | 개발·자동 회귀 |
| EC2 Spring + RDS + S3 | 실행·DB·파일 분리, 로컬과 같은 계약 | 랩 권한·비용·도메인·TLS·복구 | 기본 배포안, P-06 조건부 |
| EC2 Spring + 내부 PostgreSQL/EBS + S3 | RDS 비용·권한 부담 완화 | DB와 앱 동시 장애, 직접 백업·복원 | 예산/권한 불가 시 축소안 |
| Java Lambda | 요청 기반 운영 | 배포·초기화·스케줄 구조 검증 필요 | 비교안만, 이번 구현 제외 |

### 2.2 개발할 로컬 구조

```text
개발 PC 브라우저 → http://localhost:5173 (elder) / :5174 (guardian)
                      ├─ /elder/ 또는 /guardian/ (Vite base)
                      └─ /api/v1/ Vite proxy → Spring 컨테이너:8080
Docker Compose: PostgreSQL + Spring + LocalObjectStorage
실제 휴대폰 → 별도 망의 공인 AWS HTTPS 주소
```

PC의 localhost는 보안 컨텍스트로 취급되므로 마이크·서비스 워커 개발에 mkcert를 필수로 설치하지 않는다. 실제 TLS 암호화나 배포 쿠키의 동일 동작을 뜻하지는 않는다. 포트가 다른 두 Vite 앱은 다른 origin이며 각 앱의 Vite proxy를 통해 /api/v1을 같은 origin으로 호출한다. 인증 전환·쿠키·PWA 캐시는 배포 주소에서 다시 검증한다. [MDN 로컬 보안 컨텍스트](https://developer.mozilla.org/en-US/docs/Web/Security/Defenses/Secure_Contexts)

앱 base path와 서비스 워커 scope는 /elder/, /guardian/로 고정한다. 개발용 Compose는 DB·Spring을 실행하고 두 Vite 앱은 팀 PC에서 실행하거나 override로 띄운다. backend/DB는 loopback·내부 네트워크만 사용한다. 배포용 앱은 Vite build 결과다. .env는 깃에서 제외한다. 선택적인 로컬 폰 HTTPS/mkcert 환경은 첫 주 완료 조건에서 제외한다.

### 2.3 실제 배포할 AWS 구조와 소프트웨어 구조

```text
휴대폰/PWA (모바일 데이터·일반 Wi-Fi)
        │ https://팀이 확보한 공인 도메인
        ▼
VPC public subnet: EC2 1대 + Public IPv4 + SG-Web
 └─ Docker Compose
     ├─ Caddy :443 (공인 인증서, :80 redirect/인증)
     │   ├─ /elder/    → elder 빌드 정적 파일
     │   ├─ /guardian/ → guardian 빌드 정적 파일
     │   └─ /api/v1/   → Spring 컨테이너:8080 (외부 비공개)
     └─ Spring Security·JDBC 세션·DB jobs·워커
          ├─ private RDS PostgreSQL Single-AZ (SG-DB)
          ├─ private S3 (S3ObjectStorage, 서버만 접근)
          └─ 외부 STT·LLM·TTS·Web Push (HTTPS egress)
DB subnet group: 서로 다른 2 AZ의 private subnet, public access=false
관리: SSH 팀 IP 제한 또는 랩이 허용하는 SSM, 로그·비용·백업
```

RDS subnet group의 2 AZ는 네트워크 조건이며 Single-AZ DB를 Multi-AZ 고가용성으로 만들지 않는다. EC2와 Single-AZ RDS 장애 시 서비스가 중단되는 구조다. 앱/DB를 하나의 리전에 두며 허용 리전은 P-06에서 확인한다. 공개 EC2는 Internet Gateway와 public IP로 외부 API에 연결한다. private DB는 인터넷 공개나 NAT를 필요로 하지 않는 기본 구성이다. NAT Gateway·ALB·ASG·CloudFront·Cognito·SQS는 이 안의 필수 구성에서 제외해 첫 배포의 비용과 작업량을 제한한다. [AWS EC2/RDS 연결 구조](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/ec2-rds-connect.html)

SG-Web은 443을 사용자 접속에, 80을 HTTPS redirect/인증서 검증에 사용한다. 8080·5432는 인터넷에 열지 않는다. SG-DB는 SG-Web의 EC2로부터 5432만 허용한다. SSH 22는 팀 관리 IP만 허용하거나 랩에서 검증한 SSM으로 대체한다. RDS 연결은 TLS·서버 인증서·호스트를 검증한다. [RDS private access](https://docs.aws.amazon.com/AmazonRDS/latest/gettingstartedguide/security-public-private.html), [RDS PostgreSQL TLS](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/PostgreSQL.Concepts.General.SSL.html)

같은 프로그램을 환경 설정과 파일 어댑터로 전환한다.

| 경계 | 로컬 | AWS | 유지할 계약 |
| --- | --- | --- | --- |
| Repository | Docker PostgreSQL | RDS PostgreSQL, TLS 검증 | Flyway·트랜잭션·부분 UNIQUE·잠금 |
| ObjectStorage | 비공개 로컬 폴더 | 비공개 S3, 서버 중계 재생 | key·권한·48시간 접근 만료·삭제 job |
| AuthProvider | Spring Security/JDBC 세션 | 같은 구현, RDS 세션 저장 | 내부 guardianId·principal·폐기·CSRF |
| JobDispatcher | DB jobs | RDS jobs | outbox·dedup·lease·재시도 |
| proxy/보안 컨텍스트 | localhost/Vite proxy, mkcert 선택 | DDNS·Caddy 공인 TLS | same-origin 경로·크기·보안 헤더, 배포 쿠키/TLS 별도검증 |

AuthProvider는 Spring 인증을 내부 principal로 연결하는 경계다. 인증 구조를 두 종류로 만들지 않는다. 클라우드 어댑터는 S3만 추가한다. DB/파일 이행은 자동 호환성을 가정하지 않고 실제 계약 테스트로 확인한다.

```text
REST Controllers / Spring Security
        ↓
Application Services
 ├─ guardian·elder·pairing
 ├─ observations·condition-rules·question-config·call-plan·runtime-generation
 ├─ call·dialog·safety
 ├─ extraction·rules·summary
 └─ schedule·notification·jobs
        ↓
Domain + Repository / Adapter Interfaces
 ├─ PostgreSQL JPA + 선점 SQL (local / RDS)
 ├─ LocalObjectStorage / S3ObjectStorage
 ├─ SttProvider / LlmProvider / TtsProvider / PushProvider
 └─ AuthProvider → AuthPrincipal / JobDispatcher → DB jobs
```

외부 API 호출 중 트랜잭션을 유지하지 않는다. 알림2·요약1·실시간 생성/TTS2 워커를 초안으로 분리하고 ownerToken/lease·deadlineAt을 유지한다. 안전 알림을 일반 생성 큐 뒤에 기다리게 하지 않는다. 배포·중지 때 새 선점을 중단하고 제한 시간 내 진행 작업을 마친다. EC2 로컬 파일·메모리에만 세션·안전 기한·진행 상태를 두지 않는다.

### 2.4 스택과 버전 확정

| 영역 | 기본 제안 | 추가 조건 |
| --- | --- | --- |
| 프론트 | React, TypeScript strict, Vite, CSS/CSS Modules | 라이브러리 버전은 lockfile로 고정 |
| UI | 공통 색·큰 버튼·폼 컴포넌트 | Tailwind·shadcn은 선택, 필수 스택으로 강제하지 않음 |
| 보호자 앱 | React Router, TanStack Query, React Hook Form + Zod | 명세 기반 폼·서버 상태 관리 |
| 어르신 앱 | useReducer 상태 머신, Web Audio, VAD | 음성 처리 라이브러리는 기기 PoC 후 확정 |
| PWA | vite-plugin-pwa, 직접 서비스 워커 | 설치·푸시·알림 클릭·캐시 분리 |
| 백엔드 | Java 21, Spring Boot, Gradle Wrapper | 10/13 안정 버전·SDK 호환성 확인 후 정확한 버전 고정 |
| 백엔드 구성 | Spring Web, Security, Validation, Data JPA, Actuator | MVC로 시작, 전체 WebFlux 전환은 필수 아님 |
| 데이터 | PostgreSQL, Flyway, Spring Session JDBC | 로컬 Docker / AWS RDS, 같은 major·TLS·migration |
| 외부 HTTP | Spring HTTP client, 요청별 timeout | 필요하면 Spring AI, 제공사 SDK 추가 |
| 실행·배포 | 로컬 localhost/Vite proxy·Compose, AWS Caddy 공인 HTTPS | 로컬 mkcert 선택, AWS EC2·RDS·S3·동적 DNS·AWS CLI v2 |
| 테스트 | JUnit 5, Spring Boot Test, Testcontainers / Vitest, Playwright | DB 경합·격리·핵심 UI 검증 |
| 계약 | OpenAPI, JSON Schema, openapi-typescript | generated TS 직접 수정 금지 |

Java 21을 지원하는 Spring Boot 릴리스를 고른다. 프레임워크 최신 여부보다 팀 도구·테스트·SDK 호환성을 확인해 고정한다. [Spring Boot 요구사항](https://docs.spring.io/spring-boot/system-requirements.html)

### 2.5 저장소와 실행

```text
anbu/
  apps/elder-pwa/                 # 프론트 A
  apps/guardian-pwa/              # 프론트 B
  packages/ui/                   # 공용 접근성 컴포넌트
  packages/contracts/            # openapi.yaml, schemas, generated TS
  packages/catalog/              # observations.json, condition-rules.json, answer-frames.json, catalog.json, rules.yaml, danger.yaml, prompts/
  backend/                       # Gradle, 단일 Spring Boot 앱
    src/main/java/.../           # 2.3의 기능 모듈
    src/main/resources/db/migration/
    src/test/
  infra/local/                   # Vite proxy·Compose, 선택 HTTPS override 안내
  infra/aws/                     # compose.aws.yaml·Caddyfile·AWS 인프라 재현 설정
  docs/deployment/                # 권한/가격/기동/정지/복구/릴리스 기록
  scripts/                       # local, deploy, smoke, pause, resume, backup, rollback, cleanup
  evaluation/                    # 합성 세트·녹음 테스트·결과
  docs/decisions/                 # ADR
  docs/test-runs/                 # 실기기·통합·리허설 기록
  docs/requirements-map.md        # 제품→기능→테스트 추적
  .github/workflows/ci.yml
  compose.yaml                   # PostgreSQL + Spring + 두 PWA 빌드 + HTTPS proxy
  .env.example                   # 이름과 비밀 아닌 예시만
```

프로젝트 뼈대 작업에서 제공할 명령 계약:

```bash
docker compose -f compose.yaml -f infra/local/compose.dev.yaml up -d --build
pnpm install --frozen-lockfile
pnpm dev                           # localhost 앱2개, /api/v1 Vite proxy
./backend/gradlew -p backend test
pnpm check
```

위 명령은 현재 폴더에 구현되어 있다는 뜻이 아니라 새 저장소의 완료 기준이다. pnpm 대신 npm을 택하면 팀 전체를 같은 도구로 바꾸고 문서·CI를 갱신한다.

## 3. 데이터 모델과 저장 규칙

### 3.1 공통 계약

ID는 서버 발급 UUID, 시각은 ISO 8601 UTC, DB는 timestamptz, 사용자 날짜는 `Asia/Seoul` 기본값의 local_date다. 외부에는 camelCase JSON을 사용한다. SQL은 snake_case다. enum은 대문자 영문으로 고정하고 UI는 별도 한국어 표기를 사용한다. 메시지 예시의 UUID/NEXT_UUID 등은 가독성용 자리표시자이며 실제 schema/fixture에서는 유효한 UUID를 쓴다. 서버 발급 ID를 클라이언트가 생성하지 않는다. `turnId`·`eventId`만 요청 멱등용 클라이언트 UUID를 받는다.

### 3.2 핵심 테이블

| 테이블 | 주요 필드 | 제약·인덱스 |
| --- | --- | --- |
| guardians | id, login_email, password_hash, display_name, phone, settings_json, enabled | login_email UNIQUE, 평문 비밀번호 금지 |
| elders | id, display_name, timezone, profile_json, settings_json, status, paused_from, paused_until, active_question_config_id, version | 버전 잠금, 중지 구간 검사 |
| elder_members | elder_id, guardian_id, role | 두ID UNIQUE, Phase1 owner1명 |
| consents | id, elder_id/guardian_id, type, document_version, actor, recorded_at, revoked_at | 문서 버전·주체 |
| devices | id, elder_id, secret_hash, enabled, permission_status, last_seen_at | 비밀 해시·폐기 |
| pairing_codes | code_hash, elder_id, expires_at, consumed_at, attempts | 만료·일회성 |
| push_subscriptions | id, device_id/guardian_id, endpoint, keys_json, status | endpoint UNIQUE |
| question_configs | id, elder_id, version, status, observation_version, answer_frame_version, condition_rule_version, config_json, validated_at | elder_id+version UNIQUE, DRAFT/ACTIVE/ARCHIVED. 전체 AI 질문지 저장 아님 |
| fixed_questions | id, elder_id, revision, status, text, observation_id, answer_frame_id, options_json, notification_mode, notify_option_ids, version | 문장·보기 검사, ACTIVE는 매 통화 필수, 삭제된 버전은 새 계획 제외 |
| calls | id, elder_id, kind, is_test, skip_reason, scheduled_at, local_date, slot, close_at, status, end_reason, plan_json, progress_json, next_action, next_action_at, safety_episode_id, safety_started_at, safety_deadline_at, safety_extension_used, version | REGULAR만 elder_id+local_date+slot UNIQUE, status+next_action_at |
| call_questions | id, call_id, seq, main_question_id, clarify_of_question_id, retry_of_question_id, kind, requirement_id, requirement_type, category, generation_key, state, observation_id, observation_version, answer_frame_id, answer_frame_version, condition_id, fixed_question_id, fixed_revision, origin, text, options_json, text_hash, audio_key, prompt_version, model_id, provider_profile_version, generation_attempts, deadline_at, error_code, created_at | call_id+seq UNIQUE, generation_key UNIQUE, 생성물·재시도·실제 질문 스냅샷 |
| call_turns | id, call_id, turn_id, seq, question_id, observation_id, observation_version, answer_frame_id, answer_frame_version, condition_id, question_text, transcript, result, choice, polarity, unknown_reason, facts_json, audio_key, response_json, created_at | call_id+turn_id UNIQUE, call_id+seq UNIQUE |
| turn_requests | call_id, turn_id, request_hash, seq, state, lease_until, owner_token, response_json | call_id+turn_id UNIQUE, 소유자 조건부 갱신 |
| alerts | id, dedup_key, elder_id, call_id, rule_id, category, level, evidence_json, status, created_at, resolved_at | dedup_key UNIQUE |
| alert_states | elder_id, rule_id, category, episode_id, open, since, last_seen_date, recovery_date | elder_id+rule_id+category UNIQUE |
| alert_feedback | alert_id, guardian_id, useful, checked_at | alert_id+guardian_id UNIQUE |
| jobs | id, type, dedup_key, payload_json, state, attempts, available_at, lease_until, owner_token, deadline_at, last_error | dedup_key UNIQUE, state+available_at, 생성 deadline |
| push_deliveries | id, alert_id/call_id, recipient_id, dedup_key, state, sent_at, shown_at, clicked_at | 수신자별 dedup |
| client_events | event_id, actor_id, call_id, type, payload_json, received_at | event_id UNIQUE |
| service_windows | id, environment, starts_at, ends_at, type, reason | 계획 가동/중지 |
| run_sessions | id, started_at, ended_at, last_heartbeat_at, lab_expires_at, credential_expires_at, shutdown_at, shutdown_reason, shutdown_result_json | 계획 정지/장애 근거 |
| spring_session / spring_session_attributes | Spring Session JDBC 표준 세션·principal·만료 | 공식 schema·cleanup |

calls.kind는 REGULAR/TEST/MANUAL, is_test는 `CHECK(is_test=(kind='TEST'))`다. TEST/MANUAL은 별도 callId로 같은 날 반복 가능하며 REGULAR만 부분 UNIQUE를 적용한다.

```sql
CREATE UNIQUE INDEX uq_calls_regular_slot
ON calls (elder_id, local_date, slot)
WHERE kind = 'REGULAR' AND is_test = false;
```

TEST 이력은 정규 추세·개인 기준·완료율에서 제외하고 알림에 테스트 표시를 붙인다. MANUAL은 실제 수동 통화로 일일 집계에 포함한다. 중지 구간 [pausedFrom,pausedUntil)은 정규 일정 생성을 막고 진행 중 안전 처리는 유지한다.

planJson은 configId/version·프로필/conditionRules/관찰/보기/규칙/prompt/provider 버전·등록 질병 스냅샷·보호자 고정 문장/보기·요구사항 배열·예상 질문 수를 고정한다. **질문 요구사항 계획과 실제 생성 문장은 별도다.** base requirement는 `BASE:SLEEP` 등 6개, 질병은 `DISEASE:{conditionId}`, 고정은 `CUSTOM:{fixedQuestionId}:{revision}`이다. 계획을 고정한 뒤 설정을 바꿔도 해당 통화 계획을 소급 변경하지 않는다.

call_questions.kind는 MAIN/CLARIFY/FOLLOWUP/RETRY/SAFETY/SAFETY_AGAIN/SOFT_CHECK다. seq는 질문/응답 쌍의 전역 순서이며 mainQuestionId로 후속·재확인을 원 질문에 연결한다. progressJson의 mainCompleted/clarifyUsedByQuestion/retryUsedByQuestion/optionalFollowupCount는 별도 카운터다. 질문이 바뀌어도 과거 질문 text·보기·음성·prompt/provider 버전을 보존한다.

기존 question_sets·active_question_set_id·questionSetId·cardId 기반 전체 사전 질문지 계약은 현재 구현에서 사용하지 않는다. 해당 구조는 부록 F의 보관안에만 남긴다. 새 제품 DB가 아직 구현되지 않았다는 전제다. 기존 실행 DB가 발견되면 이름만 바꾸지 말고 데이터 이관 migration을 별도로 설계한다.

알림 dedupKey: 안전 `safety:{callId}:{episodeId}:{ruleId}`, 모호 최종 `unresolved:{callId}:{mainQuestionId}:R-07`, 미응답 `missed:{callId}`, 추세 `trend:{elderId}:{ruleId}:{category}:{episodeId}`. 구조화 결과·판정·작업 생성은 같은 트랜잭션에 넣는다. 반응 확인은 상태 회복과 구분한다.

### 3.3 턴 저장과 다음 질문 생성의 원자성

1. 인증·소유권·질문 READY/전달 이력·seq·요청 모양과 오디오 해시를 검사한다.
2. 짧은 트랜잭션으로 turn_requests PROCESSING·lease·owner를 기록한다. 같은 turnId가 DONE이면 **저장한 응답을 그대로** 반환한다. 다른 payload/같은 seq의 다른 ID는409다. 듣기 재시도/CLARIFY는 새 questionId·seq를 사용하고 이전 실패 응답도 보존한다. 진행 중이면202와 turn 요청 조회 경로를 반환한다.
3. DB 잠금 밖에서 STT·위험 분석·보기 사전·필요한 LLM 이해를 수행한다. 의미 모호와 provider/전송 장애를 서로 다른 reason으로 반환한다.
4. 짧은 트랜잭션에서 lease·call version을 확인하고 턴 결과·진행·필요한 알림/job을 함께 확정한다. 위험 또는 R-07로 통화를 종료하면 일반 생성 job을 만들지 않는다. RETRY·안전 확인 등 준비된 시스템/반복 문장은 같은 커밋에 READY로 기록하고 기존 음성을 연결해 즉시 다음 동작을 줄 수 있다. 동적 CLARIFY/FOLLOWUP은 검사/TTS까지 준비된 뒤에만 전달한다. 다음 질문이 필요하면 call_questions RESERVED 행과 `GENERATE_QUESTION` job을 동일 커밋에 넣고 next=WAIT를 반환한다.
5. 워커는 동일 generationKey로 한 질문을 생성→검사→문장 VALIDATED 저장→TTS→READY로 확정한다. 문장이 검사/저장된 후 TTS만 재시도할 때 LLM을 다시 호출하지 않는다. lease를 잃은 작업은 커밋하지 못한다.
6. 클라이언트는 WAIT의 질문 조회 경로에서 준비 결과를 받는다. READY면 ASK/CLARIFY/FOLLOWUP 등을 실행하며 원 turn의 DONE 응답을 나중에 덮어쓰지 않는다.

callId+targetSeq+kind+mainQuestionId+planVersion으로 generationKey를 서버가 만든다. 정상 재전송/start/resume는 기존 질문 또는 동일 pending job을 돌려주고 추가 생성 호출·새 질문·seq를 만들지 않는다. 외부 API가 성공한 직후 DB 저장 전 서버가 죽으면 재호출 비용이 생길 수 있다. provider가 지원하면 generationKey 기반 멱등 키를 사용하고 재호출/불확실 사용량을 별도 계측한다. 저장/진행 중복 방지와 외부 과금 exactly-once를 동일 보장으로 주장하지 않는다. READY 이후 텍스트/보기/음성은 불변이다. 설정 수정·늦은 provider 결과·재시작으로 이미 들려준 질문을 교체하지 않는다.

안전 timeout·턴 응답·생성 worker 확정은 같은 call version/잠금과 소유권 조건으로 경합을 처리한다. 안전 진입/종료/삭제/계획 정지는 보류된 일반 질문을 CANCELED로 바꾸고 job을 취소하며 늦은 결과 전달을 막는다. 서버 재시작 후 VALIDATED는 같은 문장 TTS부터, RESERVED/GENERATING은 남은 deadline과 lease를 확인해 이어가거나 기술 실패로 종료한다. 미참조 오디오는 정리한다.

### 3.4 작업 테이블·기한·재시도

DB jobs/outbox·조건부 lease·ownerToken·heartbeat를 로컬/AWS 공통으로 사용한다. 일반 푸시·요약·삭제는 기존 최대3회·5/30/120초 재시도 초안을 유지한다. 실시간 질문은 이 장기 재시도 간격을 적용하지 않고 절대 deadlineAt 안에서만 동작한다.

| 작업 | 고유 키·처리 |
| --- | --- |
| GENERATE_QUESTION | generationKey, 지정된 한 질문 생성·검사·TTS까지의 orchestration. VALIDATED 이후 문장 재생성 금지 |
| PUSH_ALERT / ANALYZE / DELETE_OBJECT | 기존 alert/job 고유키·소유권·재시도 |

문장 생성·검사·TTS 단계는 단일 GENERATE_QUESTION job의 상태로 관리한다. 현재 기본 구현에서 별도 TTS job/두 번째 처리 파이프라인을 만들지 않는다. 단계별 저장과 동일 generationKey/questionId를 사용해 문장 검사 후에는 TTS 단계부터 복구한다.

턴 선점 lease30초, 일반 job120초/heartbeat30초는 구현 초안이다. 생성 job은 7.4의10초 deadline보다 긴 lease와 짧은 갱신/소유권 검사로 설계한다. 기본 경합 검사 후 조정하고 timeout/deadline과 lease를 혼동하지 않는다. 푸시는 외부 성공 직후 서버 종료 시 재발송 가능하므로 exactly-once를 약속하지 않는다. 알림 row UNIQUE와 앱 event/tag로 중복을 줄인다.

### 3.5 로컬/S3 파일·기간·삭제

ObjectStorage는 put/open/delete/createReadTicket/exists를 제공한다. 로컬은 저장소 밖 비공개 폴더이며 AWS는 Block Public Access를 유지한 비공개 S3 버킷을 사용한다. key는 `audio/{elderId}/{callId}/{turnId}.wav`, `voice/{elderId}/{callId}/{questionId}/{textHash}.mp3`, `fixed/{elderId}/{fixedQuestionId}/{revision}/{voiceHash}.mp3`, `system/{voiceVersion}/...`다. 사용자 경로를 그대로 사용하지 않고 서버 발급 key를 검증한다. S3 버킷을 PWA 정적 공개 저장소로 쓰지 않는다.

S3 호출은 랩이 허용한 EC2 인스턴스 역할과 AWS SDK 기본 자격 증명 체인을 우선 사용한다. IAM 역할/인스턴스 profile 연결을 실제 확인하고 가능한 권한 범위를 해당 버킷 prefix의 읽기·쓰기·삭제·필요 목록으로 제한한다. LabRole 자체를 수정할 수 있다고 가정하지 않는다. 계정/키를 브라우저·Git·이미지에 넣지 않는다. 임시 자격 증명 만료·랩 재시작·EC2 역할 갱신을 P-06에서 시험한다.

파일 재생은 기존 same-origin API에서 소유권·기기 폐기·동의·기간을 매번 검사하고 S3 객체를 서버가 스트리밍한다. 최대5분 read ticket은 동일 API에 대한 티켓이며 매 요청 권한을 재검사한다. S3 presigned URL을 직접 브라우저에 넘기지 않는 기본안으로 즉시 철회 계약을 유지한다. HTTP Range·Content-Type·만료·스트리밍 중 예외를 두 어댑터에서 검증한다. 비용/부하 때문에 presigned URL로 바꾸려면 URL 만료 전 철회 한계를 별도 합의한다.

48시간은 API 접근 만료다. 서버 정리 job이 만료 녹음을 지우며 삭제 실패는 재시도·보고한다. S3 Lifecycle은 보조 정리이며 정확한48시간 물리 삭제를 보장하지 않는다. 동적 질문 음성에는 별도 보관 정책을 적용하고 최소한 진행/재개 가능 기간과 연결 기록을 보존한다. 캐시는 tenant·정확한textHash·voice/provider/version별로 격리한다. 개인화 음성과 원 녹음은 공개하지 않는다. 시스템/고정 캐시는 별도 prefix/태그로 구분한다. 보관기간은 Q-09에서 정하며 녹음48시간 접근 만료와 혼동하지 않는다. 첫 구현은 녹음 버킷의 versioning을 비활성화하는 초안이며 활성화 시 이전 버전/삭제 마커도 함께 정리해야 한다. [S3 Lifecycle 비동기 만료](https://docs.aws.amazon.com/AmazonS3/latest/userguide/lifecycle-expire-general-considerations.html)

서버가 꺼져 있어도 재기동 후 만료 접근을410으로 차단하고 미처리 정리를 실행한다. 동의 철회·삭제·탈퇴는 접근 즉시 차단→DB/S3/작업 payload 삭제→진행 조회다. 텍스트90일은 Q-09 초안이며 역할 테스트 종료 후 데이터 삭제와 백업 잔존 기간도 정한다. local↔S3 contract test·객체 손실/권한 실패·API/S3 통신 실패를 실제 랩에서 검증한다.

### 3.6 관찰 항목·질병 기준·고정·생성물 계약

`observations.json`은 id/category/trend/allowedAnswerFrameIds/allowedSlots/coverageGroup/allowedFollowupTypes를 정의한다. **기본 category는 SLEEP/MEAL/MOOD_SOCIAL/BODY/MEDICATION/MEMORY의6개**다. condition-rules.json이 등록 질병별 추가 핵심의 허용 observation·안전 문장 범위·답변 틀·검사·대체 템플릿을 연결한다. 질병은 새로운 일곱 번째 기본 category가 아니라 `requirementType=DISEASE`인 추가 질문이다. 원 category와 conditionId를 모두 보존한다.

대답 틀은 THREE_LEVEL/YES_NO/PAIN_LEVEL/MEDICATION/MEDICATION_APPLICABILITY/FREE다. optionId·polarity·trend는 서버 기준이며 AI가 바꾸지 못한다. 약이 없는 어르신도 MEDICATION 기본 질문을 생략하지 않는다. 복용 약 유무 확인용 MEDICATION_APPLICABILITY는 YES/NO, polarity=null·trend=NONE·기록용이고 NO를 미복용 BAD로 해석하지 않는다. 약 등록된 경우 due dose 정보가 있으면 승인된 복약 틀을 쓰고, 시각 전이면 승인된 약 관리 관찰을 사용한다. 인지/기억은 매 통화1개지만 점수/정답 퀴즈/진단 없이 trend=NONE이다.

보호자 고정은 문장·빈도(매 통화)·대답 틀·보기·알림 모드를 등록/검사한 뒤 config에 연결한다. 매 통화 추가되는 필수 질문이며 AI가 문장을 재작성·누락하지 않는다. 기존 ‘매일 꼭3개’와 목록 밖 하루1개 제한을 적용하지 않는다. 고정 등록 최대5개는 운영 초안(Q-12)이고 장기적으로 숫자를 바꾸더라도 활성 고정은 전부 묻는다. 메뉴명은 미정이며 문서/UI 초안에서는 ‘고정 질문(가칭)’으로 쓴다.

동적 생성은 origin=AI_RUNTIME, 고정=GUARDIAN, 동일 항목의 일시 장애 대체=CATALOG다. 안전/듣기 재시도 등 준비된 시스템 문장은 origin=SYSTEM이며 쓰기 LLM/실시간 TTS 없이 READY로 연결한다. RETRY는 원 문장/보기 의미와 음성을 재사용하되 새 questionId/seq를 부여한다. 현재 기본안은 임의 AI_OUTSIDE 제안을 하지 않는다. 허용 항목 밖 질문은 보호자가 직접 등록할 수 있고 observationId=null·trend=NONE·기록용 또는 지정 보기의 R-41 주의로 다룬다. 고정이라는 이유로 자유 답변에 BAD/진단 규칙을 새로 만들지 않는다. 위험 감지와 M-01의 최종 모호 처리는 모든 질문에 공통이다.

생성물 예시(READY에만 text/audio 제공):

```json
{
  "questionId":"UUID", "callId":"UUID", "seq":1, "mainQuestionId":"UUID",
  "kind":"MAIN", "requirementId":"BASE:SLEEP", "requirementType":"BASE",
  "category":"SLEEP", "observationId":"sleep_quality", "observationVersion":1,
  "conditionId":null, "fixedQuestionId":null, "origin":"AI_RUNTIME",
  "answerFrameId":"THREE_LEVEL_BAD_NEUTRAL_GOOD", "answerFrameVersion":1,
  "trend":"CATEGORY", "text":"지난밤 잠은 어떠셨어요?",
  "options":[{"id":"BAD","label":"못 잤어요","polarity":"BAD"},
             {"id":"NEUTRAL","label":"그냥 그래요","polarity":"NEUTRAL"},
             {"id":"GOOD","label":"잘 잤어요","polarity":"GOOD"}],
  "state":"READY", "audioUrl":"READ_TICKET_URL",
  "generatedBy":{"promptVersion":"runtime-question-v1","modelId":"TO_BE_SELECTED"}
}
```

정확한 text·보기 의미·관찰 항목·참조 사실은 출력 검사 후 저장한다. 생성된 카드 UUID가 달라도 같은 observationId/trend/버전의 일일 집계는 이어진다. 매번 문장이 달라진다는 이유로 추세를 새로 시작하지 않는다. 이전 대답을 인용할 때는 서버가 제공한 검증 사실만 사용하고 ‘어제’는 실제 사용자 날짜와 일치해야 한다.

## 4. API와 모듈 계약

### 4.1 공통

경로 `/api/v1`, JSON UTF-8, 보호자 인증은 Spring Security 서버 세션 쿠키, 어르신 인증은 Authorization: Device opaque token이다. 보호자 변경 요청은 CSRF 토큰 헤더를 포함한다. 서버가 기기 토큰을 통해 elderId를 결정한다. 모든 접근은 소유권을 확인한다. 타인 자원은 404, 미인증 401, 상태 충돌 409, 만료 410, 규칙 위반 422, 외부 일시 장애 503이다. 오류는 `{error:{code,message,requestId,details}}`, 목록은 `{items,nextCursor}`다.

변경 요청에는 `Idempotency-Key`, PATCH에는 version을 받는다. 타임아웃 재시도는 같은 키를 사용한다. 동일 키로 다른 요청이면 409다. 멱등 기록 기간은 최소 24시간, 턴 결과는 call 보관 기간까지다. API 응답에서 ORM Entity를 직접 직렬화하지 않는다.

### 4.2 보호자 API

| 메서드·경로 | 동작 | 응답·특수 조건 |
| --- | --- | --- |
| GET /me · PUT /me | 프로필·알림 설정 | guardian, elders 요약 |
| POST /me/consents | 본인 약관 기록 | 204 |
| GET /auth/csrf | CSRF 토큰 준비 | token·headerName, 인증 전 login에도 적용 |
| POST /auth/register · POST /auth/login | 가입·세션 로그인 | 201 / 200, Secure 세션 쿠키 |
| POST /auth/logout | 세션 폐기 | 204, CSRF 검증 |
| DELETE /me | 소유 어르신 포함 탈퇴 | 202 deletionJobId, 명시적 재확인 |
| POST /me/push-subscriptions · DELETE /me/push-subscriptions/{id} | 보호자 기기 구독 | 201 / 204 |
| POST /elders | 등록 | 201 elderId, SETUP |
| GET /elders/{id} · PATCH /elders/{id} | 프로필·질병·복약·생활·시간 | version, configNeedsValidation·질병 추가 요구사항 preview, 진행 통화 영향 없음 |
| DELETE /elders/{id} | 삭제 | 202 삭제 job |
| POST /elders/{id}/consents · DELETE /elders/{id}/consents/{type} | 고지 확인·철회 | 204 / 202. 실제 본인 동의를 보호자 동의로 대체하지 않음 |
| POST /elders/{id}/pause · DELETE /elders/{id}/pause | 기간 중지·해제 | 진행 중 안전 확인은 취소하지 않음 |
| GET /elders/{id}/question-config | 현재6영역·질병 추가·고정 구성 | configId/version/status·예상 질문 수·검사 경고 |
| PUT /elders/{id}/question-config | 구성 검증·활성 버전 저장 | 200 새config/version, 고정/condition registry 검사, 전체 LLM/TTS 생성 없음 |
| POST /elders/{id}/fixed-questions | 직접 입력 고정 등록 | 201 id/revision, 문장/보기 검사 실패422, origin=GUARDIAN |
| PATCH /elders/{id}/fixed-questions/{fixedQuestionId} | 문장·보기·활성 수정 | version·새revision, 새 통화부터 반영, 진행 통화 원문 유지 |
| DELETE /elders/{id}/fixed-questions/{fixedQuestionId} | 고정 삭제 | 204, 이후 계획 제외, 과거 기록 스냅샷 보존 |
| POST /elders/{id}/pairing-codes | 6자리·10분 연결 코드 | 코드·만료 시각, 발급 제한 |
| GET /elders/{id}/devices · DELETE /elders/{id}/devices/{deviceId} | 연결 확인·폐기 | 체크리스트 / 204 |
| POST /elders/{id}/ring-now | 즉시 테스트 알림 | 201 callId, test=true |
| GET /elders/{id}/today | 오늘 상태 | 통화·영역별 사실·알림·요약 |
| GET /elders/{id}/calls?from=&to=&cursor= | 기록 목록 | 기간 최대 31일 |
| GET /elders/{id}/calls/{callId} | 대화·규칙·요약 | 실제 생성/고정 질문·문장/보기·질병/규칙 근거 스냅샷 |
| GET /elders/{id}/calls/{callId}/turns/{seq}/audio | 녹음 | url, expiresAt / 410 |
| GET /alerts?status=&cursor= | 내 알림 | 확인 필요 우선 |
| POST /elders/{id}/alerts/{alertId}/feedback | 확인·유용성 | useful true/false, checkedAt |
| POST /me/events | 표시·클릭 보고 | eventId 멱등, 204 |
| GET /catalog | 예시·대체 카드·관찰 항목·대답 틀·질환 후보 | 버전·허용값, 진단·점수 없음 |
| GET /jobs/{jobId} | 내 삭제·관리 작업 진행 | owner 검사, 비밀 payload 제외. 실시간 질문은 어르신 질문 조회 API |

### 4.3 어르신 API

| 메서드·경로 | 동작 | 계약 |
| --- | --- | --- |
| POST /elder/pair | 연결 코드 소비 | deviceToken은 최초 응답만, rate limit |
| POST /elder/consents | 본인 동의·AI 고지 | documentVersion, type, 204 |
| PUT /elder/push-subscription | 구독·갱신 | endpoint 및 keys |
| GET /elder/home | 대기·이어서 하기 | 다음 시간·현재 call·보호자 연락처 |
| POST /elder/test-call | 권한·음성 확인 | test call 계획 |
| POST /elder/calls/{id}/start | 시작·재개 | 200 planSummary/currentSeq/next, 첫 동적 질문은 WAIT 가능, 같은 호출 재시도는 같은 질문 |
| POST /elder/calls/{id}/turns | 턴 처리 | multipart meta JSON + WAV |
| GET /elder/calls/{id}/turn-requests/{turnId} | 답변 해석 처리 중 조회 | PROCESSING / DONE의 불변 response, 질문 생성 진행과 구분 |
| GET /elder/calls/{id}/questions/{questionId} | WAIT 질문 준비/재개 | state·READY면next·실패/취소면종료동작, tenant/device 소유권 검사 |
| POST /elder/calls/{id}/end | 완료·사용자 종료 | 결과·요약 상태 |
| POST /elder/calls/{id}/postpone | 30분 연기 | 남은 횟수, 초과 409 |
| POST /elder/events | 실기기 이벤트 | eventId·type·timing, 204 |

### 4.4 주요 메시지와 WAIT 계약

턴 meta는 이미 전달한 서버 questionId를 사용한다. kind·본문·보기·plan을 프론트가 결정하지 않는다.

```json
{"turnId":"UUID","seq":1,"questionId":"UUID","speechMs":2100,"noSpeech":false,"clientTiming":{"vadWaitMs":2000}}
```

서버는 questionId/seq/READY·소유권·현재 진행 상태를 비교한다. 현재 질문은 plan의 observation/frame 버전과 일치해야 한다. noSpeech=true면 audio 생략 가능하며 WAV·크기·길이는 서버도 검사한다.

답변 해석 완료 후 다음 질문 생성 중인200응답:

```json
{
  "turnId":"UUID","seq":1,"result":"CHOICE","choice":"GOOD","polarity":"GOOD",
  "unknownReason":null,"alert":null,"callStatus":"IN_PROGRESS",
  "next":{"action":"WAIT","questionId":"NEXT_UUID","targetSeq":2,
          "phase":"GENERATING","pollUrl":"/api/v1/elder/calls/CALL_UUID/questions/NEXT_UUID",
          "retryAfterMs":1000,"deadlineAt":"2026-10-04T00:00:10Z"},"requestId":"UUID"
}
```

질문 조회가 READY일 때(아래 text는 실제 생성·검사 후 저장된 문장):

```json
{"questionId":"NEXT_UUID","state":"READY",
 "next":{"action":"ASK","kind":"MAIN","seq":2,"questionId":"NEXT_UUID",
         "mainQuestionId":"NEXT_UUID","category":"MEAL","requirementId":"BASE:MEAL",
         "text":"오늘 식사는 어떠셨어요?","audioUrl":"READ_TICKET_URL"}}
```

모호 후속 확인에도 대답을 확정하지 못했을 때:

```json
{"turnId":"UUID","seq":3,"result":"UNKNOWN","choice":null,"polarity":null,
 "unknownReason":"SEMANTIC_UNRESOLVED","alert":{"ruleId":"R-07","level":"CHECK_REQUIRED","deliveryState":"PENDING"},
 "callStatus":"PARTIAL","next":{"action":"END_CHECK_REQUIRED","reason":"ANSWER_UNRESOLVED"}}
```

result는 CHOICE/UNCLEAR/UNKNOWN/FREE, next.action은 WAIT/ASK/RETRY/CLARIFY/FOLLOWUP/SAFETY/SAFETY_AGAIN/SOFT_CHECK/END/END_SAFETY/END_HOTLINE/END_CHECK_REQUIRED/END_DIFFICULTY다. WAIT에는 text/audioUrl을 넣지 않는다. END 계열에도 질문 필드를 넣지 않는다. ASK/CLARIFY/FOLLOWUP/RETRY 등에는 READY questionId·seq·kind·audioUrl을 제공한다.

HTTP202는 **원 답변 처리 중**이고 next=WAIT는 **답변 저장 뒤 다음 질문 준비 중**이다. 질문 조회 state는 RESERVED/GENERATING/VALIDATED/SYNTHESIZING/READY/FAILED/CANCELED, WAIT phase는 생성 단계만이다. WAIT와 질문조회는 서버deadlineAt을 함께 반환하며 클라이언트 임의 시간으로 기한을 연장하지 않는다. 기본poll1초→2초 상한 backoff와7.4 deadline을 쓰며 실패 시 무한poll하지 않는다. 기존 questionSetId/cardId/전체audioUrls 계약과 혼용하지 않는다.

작업 envelope는 `{jobId,type,payloadVersion,dedupKey,availableAt,deadlineAt}`와 type별 payload다. HTTP DTO와 내부 job DTO를 분리한다.

### 4.5 기기 토큰·오디오 한도

기기 토큰은 충분한 무작위 비밀로 만들고 서버는 해시를 보관한다. JS와 서비스 워커의 공유를 위해 IndexedDB에 저장하고 XSS 방어를 적용한다. IndexedDB가 XSS에 안전한 저장소라고 설명하지 않는다. 재연결하면 기존 토큰을 폐기한다.

WAV는 mono PCM16 16kHz를 기본 계약으로 한다. 턴 파일 최대 2MB, 발화 최대 60초를 구현 초안으로 둔다. 20초 경과는 표시만 하고 말 중간에 자르지 않는다. 최대치를 초과하면 정중히 짧게 다시 답해 달라고 요청하며 UNKNOWN으로 자동 판정하지 않는다. 기기·STT 검증 후 코덱을 바꾸면 API 스키마와 두 프론트/백엔드 테스트를 같이 바꾼다.

## 5. 핵심 동작과 상태

### 5.1 활성화와 통화별 요구사항 계획

어르신 상태는 SETUP/ACTIVE/PAUSED/DELETING이다. ACTIVE 조건은 검증된 question config, 연결 기기, 본인 동의·AI 고지·보호자 고지, 실제 시험 통화 성공이다. 전체 질문지 검토/음성 사전 생성 완료는 조건이 아니다. config 상태는 DRAFT→ACTIVE→ARCHIVED이고 생성/RENDERING 단계를 두지 않는다.

매 통화 **수면·식사·마음/사회·신체·복약·인지/기억 각각 1개**를 계획한다. 등록된 질병별 핵심 질문과 활성 보호자 고정을 별도 추가한다. 시간대1~2회이면 이 요구사항은 각 통화에 적용한다. 질병 없는 경우 질병 추가 0개, 고정 없는 경우 고정 추가 0개다. 인지 주1회·질환별 기본영역 비활성·약 없음 복약영역 제외는 이번 확정과 충돌하므로 적용하지 않는다.

```text
등록/수정: 프로필·질병·고정 문장 → config 검사/버전 활성화(전체 LLM 생성 없음)
정규통화 계획: 기본 6개 + 질병별 핵심 + 보호자고정 → 요구사항/버전 스냅샷
시작/다음질문: 다음 요구사항 확정 → 동적LLM 한문장(고정은원문) → 서버검사 → TTS → READY/ASK
대답: STT·위험·보기/LLM이해 → 저장·판정 → CLARIFY/안전/다음요구사항/종료
```

고정 질문과 질병 요구사항을 LLM이 임의로 줄이지 못한다. 프로필/고정 수정은 다음 새 계획부터 반영한다. 진행 중 통화의 요구사항·provider·prompt 버전은 유지하며 생성 문장은 그 순간의 검증된 대화 사실을 입력으로 만들 수 있다.

### 5.2 실시간 생성·검사·보호자 고정

서버가 다음 requirementId·category·observationId·frame·고정 여부·조건/복약 시각·문맥 허용 범위를 먼저 정한다. LLM은 **그 범위에서 현재 필요한 한 질문의 문장**을 만든다. 전체 카테고리/순서/상한/알림 기준을 다시 정하지 않는다. 6개 기본 질문 및 질병 핵심은 매 통화에 생성하며 이전 날짜 전체 질문지를 재사용하는 모드가 아니다. 같은 텍스트가 우연히 같으면 TTS 캐시 사용은 가능하다.

검사 순서: 출력 schema→요구사항/항목/보기 의미 일치→한 가지 질문·존댓말·금지 문장·개인정보→현재 시점/참조 사실/복약 시각→통화계획/중복 질문 검사다. 진단·약 변경 지시·점수·퀴즈·무거운 질문·부정 의문문·근거 없는 전날 사실·두 항목 질문을 막는다. AI 자기평가로 승인하지 않는다. 기본 50자 권장, 길어지면 정리/재생성하고 검사 실패 문장을 음성으로 만들지 않는다.

금지/형식 오류는 기한 내 수정 생성 1회까지 허용하고, 계속 실패하면 **같은 항목의 검증된 단일 대체 문장**을 사용한다. 이는 순간 provider 오류 처리이며 전체 사전 생성 방식으로 전환한 것이 아니다. 질병 핵심의 대체도 같은 condition/관찰 의미를 유지한다. 고정 문장 검사는 등록 시 수행하므로 통화 중 LLM이 고정 텍스트를 바꾸지 않는다. TTS가 끝나기 전에는 질문 전달/마이크 대기를 시작하지 않는다.

보호자 ‘고정 질문(가칭)’ 입력: 문장→허용 관찰 항목 매핑 또는 기록형 FREE→대답 틀/보기 확인→문장/동의/범위 검사→등록. 활성 상태의 고정 CRUD/프로필 변경은 config 검사와 새 활성 버전 저장을 같은 커밋에 묶는다. 검증 실패는422로 이전 활성 설정/프로필/고정을 유지하며 새 통화가 미검증 상태를 읽지 않게 한다. 최초SETUP의 미완성 입력은DRAFT/configNeedsValidation로 표시한다. AI가 매핑을 제안해도 보호자가 선택·확인하고 서버가 검증한다. 활성 고정은 전부 매 통화에 넣는다. 문장 수정은 새 revision, 삭제는 이후 계획 제외이며 기존 기록을 변경하지 않는다. 기록만이 기본이고 보호자가 특정 보기를 알림 대상으로 정하면 R-41 CAUTION이다. FREE가 유효하게 이해되면 기록/요약이며, 뜻이 모호하면 M-01 흐름을 적용한다.

질병 핵심은 condition-rules.json의 승인된 항목·틀에 연결한다. 기타/미지원 질병은 임의 의료 질문을 생성하지 않고 코드에 등록된 기록형 일반 불편 확인 템플릿을 추가 핵심으로 사용하고 등록 상태를 표시한다. 상세 질병별 매핑 확정은 Q-02지만 ‘등록 질병을 질문에서 누락’은 허용하지 않는다. 표현과 코드 매핑은 팀 검토하며 의료 진단이란 주장을 하지 않는다.

### 5.3 기본 6개·질병 추가·보호자 고정과 질문 수

| 요구사항 | 매 통화 개수·선택 |
| --- | --- |
| 기본 6영역 | category별 MAIN 1개, 모두 포함. 영역 안의 관찰 항목은 적합성/최근상태/시간대를 서버가 선택하고 문장을 생성 |
| 등록 질병 핵심 | 중복 등록을 정리한 conditionId별 MAIN 1개 추가, 기본 6영역의 질문을 대체하지 않음 |
| 보호자 고정 | 활성 fixedQuestionId별 MAIN 1개 추가, 정확한 문장 유지 |
| 복약 추가 확인 | 기본 복약 질문으로 표현/시간대가 맞지 않는 별도 미확인 dose 요구가 있으면 추가, 같은 dose 중복 금지 |
| 모호 후속 확인 | MAIN/선택FOLLOWUP 각각 최대 1회 CLARIFY, 같은 observation/보기 의미 유지, 원문 의미를 확정하기 위한 질문 |
| 선택적 일반 후속 | 통증 부위/원인 등 합계2회 초안, 필수 질문을 빼지 않음 |
| 안전/부드러운 확인 | 기존5.6 계약, 일반 질문 수와 별도 |

`mainQuestionCount = 6 + 등록 질병 수 + 활성 고정 수 + 별도 복약 추가 수`다. 기존 통화당7개·보호자매일꼭3개·목록밖하루1개·인지주1회 제약은 적용하지 않는다. 기본 6개+질병 2개+고정 1개이고 별도복약이 없으면 MAIN 9개다. 모든 MAIN/선택FOLLOWUP에 CLARIFY 1회와 선택적 후속 2회가 발생하면 일반 문장 수 상한은 `2×(MAIN 개수+2)`; RETRY·안전 시스템문장은 별도다. 모호 후속을 일반 후속 2회 예산 때문에 생략하고 곧바로 알리지 않는다.

위 개수는 정상 완료할 통화의 계획이다. 안전·최종 모호·기술 실패·사용자 중단으로 조기 종료하면 남은 요구사항을 NOT_ASKED와 이유로 보존하고 PARTIAL로 표시한다. 위험 상황에서 기본 6개을 채우려고 대화를 강제로 계속하지 않는다. 고정은 매 통화 필수 포함이라는 의미다. 복약·질병·보호자고정·최근 악화가 우선순위와 observation 선택에 반영되되 카테고리 기본 6개과 모든 필수 요구사항을 누락하지 않는다. 기본 영역 질문과 질병 핵심은 같은 문장을 중복 생성하지 않도록 서로 다른 승인 관찰 범위/표현을 선택한다. 동일 conditionId 또는 동일 fixedQuestionId의 중복 등록/계획만 제거하며 뜻이 비슷하다는 이유로 사용자가 등록한 다른 고정 문장을 자동 삭제하지 않는다.

질문 수를 서버가 preview하고 예상 길이/비용을 보호자에게 보여준다. 과다 구성에는 조정 권고를 표시하되 7개에서 자르지 않는다. 물리적 운영 한도를 추가하려면 Q-03에서 팀이 합의해 저장/활성화 시 명시적으로 검증하고, 실행 중 조용한 누락을 만들지 않는다. 의료 처방을 변경하라는 안내를 하지 않는다.

복약 시각T는 기존 초안처럼 T+30분 이후 적합한 통화에서 확인한다. 아직 복약 시각 전이면 미복용 BAD로 처리하지 않고 시간에 맞는 기본 복약관리 관찰 질문을 쓴다. 약 없는 경우 3.6의 유무 질문을 사용한다. 마지막 통화 뒤 복약은 다음 날 첫 통화의 전날 시각 문장으로 정확히 연결하며 doseDate+doseSlot으로 중복을 막는다.

최근 BAD는 해당 기본 영역의 observation을 우선 재확인하게 한다. LLM에는 실제 날짜·원문 근거가 있는 요약 사실만 전달하며 문장이 바뀌어도 동일 추세 축을 유지한다. 모든 위험 감지는 어떤 requirement/kind의 대답에도 적용한다.

### 5.4 통화 상태 머신

| 상태 | 의미 | 주요 전이 |
| --- | --- | --- |
| SCHEDULED | 예정 | 시간 도달→RINGING, 설정 취소→CANCELED |
| RINGING | 알림 후 대기 | 시작→IN_PROGRESS, 연기→POSTPONED, 기한→MISSED |
| POSTPONED | 나중에 받기 | 30분 뒤→RINGING, 마감→MISSED |
| IN_PROGRESS | 질문준비·진행·잠시 중단 | 전체 필수 완료→COMPLETED, 모호/기술 실패/안전 종료·30분 활동 없음→PARTIAL |
| COMPLETED | 모든 필수 MAIN 완료 | endReason=NORMAL. 모호/안전/기술 실패를 정상 완료율에 포함하지 않음 |
| PARTIAL | 시작했으나 필수 질문을 모두 완료하지 못함 | endReason=ANSWER_UNRESOLVED/TECHNICAL_FAILURE/SAFETY/HOTLINE/INACTIVITY/USER_END 등, 받은 기록 보존·R-10 미생성 |
| MISSED | 시작하지 않음 | 마감 전 늦은 시작→IN_PROGRESS, 이후 상태 유지 |
| CANCELED | 설정 변경·중지로 취소 | 종결 |
| SKIPPED | 수동 테스트 종료·서비스 정지·인프라 장애 구간 보류 | 정규 통화의 단순 연기 만료에 사용하지 않음 |

다음 안부와 3시간 이상 간격, 마감은 예정+3시간·다음 예정 10분 전·그날 23:59 중 이른 값이다. 계획된 랩/서비스 정지 구간의 정규 일정은 SKIPPED와 reason=SERVICE_PAUSED로 보류한다. 예기치 않은 서버 장애 구간은 INFRA_INTERRUPTION으로 기록한다. 시스템 장애를 사용자 미응답으로 판정하지 않으며 구분 근거는10.5에 저장한다.

재알림 초안은 5분 간격 2회→마지막 재알림 60분 뒤 최종→10분 뒤 미응답이다. 09:00→09:05→09:10→10:10→10:20 순서다. 연기는 30분·하루 2회이며 재알림 순서를 다시 시작하되 closeAt을 넘기지 않는다. 연기 후 마감까지 응답하지 않은 경우도 MISSED다.

스케줄러는 5초마다 due 행을 선점한다. 전이는 status/version/nextActionAt을 검사하고 call 변경과 notification job을 같은 트랜잭션에 쓴다. 한 번 울릴 때 plan을 고정하고 이후 알림에서 새 질문을 고르지 않는다. 서버 재기동 후 처리 가능한 작업을 복구하지만 만료된 테스트 일정은 SKIPPED와 reason=TEST_EXPIRED로 종결한다. 랩 정지·배포·장애 구간의 정규 일정은10.5에 따라 보류한다.

### 5.5 한 턴·모호 후속 확인·기술 실패

앱은 질문 READY→음성재생→마이크/VAD→녹음업로드→답변처리→WAIT 또는 다음동작 순서다. 반이중으로 시작하고 AI 음성 재생 중 끼어들기는 기본 지원하지 않는다. WAIT 중 마이크와 ‘응답 없음’ 타이머는 켜지 않으며 생성시간을 어르신 응답 지연으로 기록하지 않는다.

서버는 소유권/seq/멱등→STT→위험 분석→보기 사전→필요시 LLM 이해→서버검사→원자 저장 순서다. 위험은 일반 CLARIFY보다 우선한다. result/unknownReason과 alert.level은 별도 필드지만 **최종 모호에는 R-07 알림을 반드시 함께 생성**한다.

| 입력·처리 결과 | 다음 동작·판정 |
| --- | --- |
| 의미 확정 | CHOICE/FREE 저장, 필요한 선택후속 또는 다음 MAIN 생성 |
| 유효 발화지만 의미/보기 불명확 | UNCLEAR 저장→해당 MAIN/선택FOLLOWUP의 CLARIFY 1회 생성·재생. 보기를 분명하게 제시하거나 한 의미만 다시 확인 |
| CLARIFY에도 의미 불명확 | UNKNOWN/SEMANTIC_UNRESOLVED + R-07 CHECK_REQUIRED·푸시job 동시저장, PARTIAL/endReason=ANSWER_UNRESOLVED, END_CHECK_REQUIRED |
| 소리 도착했으나 읽을 수 없는 발화·무음 | RETRY 1회. 정상 서비스 상태에서 재응답도 확보/해석 못하면 UNKNOWN/RESPONSE_UNRESOLVED + R-07, 동일 최종 처리 |
| STT/LLM provider 오류·네트워크/서버/생성 장애 | SYSTEM_FAILURE로 기록, 유효 답변을 임의 UNCLEAR로 바꾸지 않음. 제한 재시도 후 UNKNOWN/TECHNICAL_FAILURE·END_DIFFICULTY, 기술 문제 표시. R-07 건강 확인 요청으로 오표시하지 않음 |
| BAD의 선택적 후속 | 승인된 범위의 FOLLOWUP1개, 선택후속 총2회. 뜻이 모호하면 확인 1회 후 최종 R-07 적용 |
| 위험 발화 | 일반 생성 중지,5.6 안전 정책 |

CLARIFY는 일반 상황을 더 알아보는 FOLLOWUP과 별도다. 첫 모호함만으로 R-07을 생성하지 않는다. 유효한 후속 확인 뒤에도 모호한 경우에 알린다. CLARIFY는 clarifyOfQuestionId로 대상MAIN/FOLLOWUP을 연결하고 대상별 1회만 허용한다. mainQuestionId는 전체 후속 계열의 원 MAIN이며 둘을 혼동하지 않는다. RETRY는 대상 질문의 의미/문장을 반복하는 새seq이고 retryOfQuestionId로 연결해 대상별 1회만 허용한다. 듣기 재시도 안내는 짧은 시스템 문장을 쓰되 답변 기준은 원 질문/보기다. RETRY/CLARIFY의 확정 응답은 대상 질문의 해석 결과로 연결하고 MAIN 완료는 한 번만 올린다. 기존 UNCLEAR 턴/DONE 응답을 덮어쓰지 않으며 원 응답·확인 응답 모두 조회할 수 있다. RETRY 뒤 같은 대상의 의미확인이 필요하면 남은 CLARIFY 1회만 쓰며 RETRY/CLARIFY 재귀 체인을 만들지 않는다. 재시도/새로고침으로 이 횟수를 초기화하지 않는다. FREE가 정해진 보기로 분류되지 않는다는 이유만으로 모호하다고 하지 않고 사실을 이해했는지 검사한다. 정해진 보기로 뜻이 명확한 ‘그냥 그래요’(NEUTRAL)·복약 ‘기억이 안 나요’(등록된 복약 보기)는 의미 해석 실패와 구분한다. 후자는 기존 복약 규칙에 연결하며 모호한 문장/일반 발화를 임의로 이 보기로 넣지 않는다.

R-07은 ‘응답 내용을 확인하지 못했으니 보호자가 확인해 주세요’라는 근거를 전달하며 자해/신체 위험으로 확정했다고 표시하지 않는다. 원 질문·두 응답·미해결 이유를 보존하고 나쁜 상태 값으로 추세에 넣지 않는다. 기술 실패와 R-07은 서로 다른 종료 이유·검증 사례다. 위 구분은 이번 결정의 구현 분류이며 안전 무응답 R-02와 통화 시작 안함 R-10도 별도로 유지한다.

### 5.6 위험과 안전 확인

위험은 현재 본인 사건인지, 부정인지, 지난 일인지 확인한다. 전체 문장에 과거 단어가 하나 있다고 현재 사건을 무시하지 않는다. 예: “어제는 괜찮았는데 지금 못 일어나겠어”는 현재 위험으로 다룬다. 사전이 섞인 문장의 범위를 확정하지 못하면 LLM으로 확인하거나 안전 되묻기로 간다.

안전 질문: “지금 도움이 필요하세요? 네, 아니요로 말씀해 주세요.”

안전/재확인/종료 시스템문장은 배포 자산으로 준비해 일반 LLM 생성/TTS 큐에 의존하지 않는다. 안전 진입 시 보류된 일반 생성은 취소하고 기한은 기존대로 계산한다. M-01의 일반 모호 R-07이 현재 신체 위험·자해 안전 정책을 대체하지 않는다.

- 예·새 현재 위험 표현: R-01 CHECK_REQUIRED, 통화 END_SAFETY.
- 아니요: R-03 CAUTION, 남은 일반 질문을 이어간다.
- 애매·전사 실패: SAFETY_AGAIN 1회. 두 번째도 불명확·무응답이면 R-02 CHECK_REQUIRED.
- 앱의 안전 듣기 무응답은 음성 재생 완료 후 각 20초다. 서버 초기 safetyDeadlineAt은 안전 episode 시작+60초다.
- 서버가 SAFETY_AGAIN을 확정할 때만 1회 `min(episodeStartedAt+90초, max(기존기한, now+40초))`로 연장한다. extensionUsed=true를 같은 트랜잭션에 쓰며 새로고침·event·재요청으로 재연장하지 않는다.
- 서버 기한 전에 safety 턴 요청이 선점됐다면 타임아웃 처리 전에 그 요청의 유효 lease·최대 6초 처리 deadline을 확인한다. 응답 처리 도중 동시에 무응답 알림을 확정하지 않는다. lease가 만료되면 R-02를 확정하고 늦은 답은 추가 사실로 기록한다.
- 첫 재생+듣기20초+재생+두 번째 듣기20초+업로드·STT를 타임라인 시험한다. 발화 중 침묵과 답하기 전 무응답을 구분한다. 긴 답변·지연은 episode 전체 최대90초와 처리 유예를 초과할 수 있어 제한을 표시하고, 타이머를 임의로 멈추지 않는다.
- 앱 숨김·네트워크 끊김은 안전 기한을 멈추지 않는다. 다만 AWS 앱/DB 또는 랩이 중단되면 실행할 수 없으므로 가동 중 조건을 명시하고 재기동 시 지연된 안전 처리를 별도 복구한다.

분명한 본인의 자해 의도는 시점 부사가 없어도 현재로 다룬다. “죽고 싶어”, “살기 싫어”에서 time=UNKNOWN이 나왔다는 이유만으로 R-04를 빠뜨리지 않는다. “요즘·자꾸·계속·매일 죽고 싶어”는 지금도 지속되는 의도인 ONGOING으로 정규화하고 현재처럼 R-04 CHECK_REQUIRED로 간다. 명확한 과거 종료(“예전엔 그랬지만 지금은 아니야”), 부정, 타인·인용, 관용 표현은 먼저 제외한다. ONGOING은 time enum을 늘리는 대신 currentOrOngoing=true와 time=NOW로 저장한다.

`explicit && aboutSelf && !negated && !pastResolved && !quotedOrOther && currentOrOngoing`가 R-04 조건이다. 자기 의도라는 문맥이 명확하고 과거·타인·부정 단서가 없으면 시점 생략도 time=NOW, currentOrOngoing=true다. “죽고 싶었던 날이 있었어”처럼 과거인지 지속인지 불명확한 경우는 현재 기본값을 억지로 적용하지 않고 확인한다. 사전과 LLM 양쪽에 같은 정책을 적용하고 server SafetyPolicy가 검증한다.

애매한 죽음 표현은 R-05 CAUTION+부드러운 확인 1회다. LLM 실패 시 사전이 명확한 현재/지속 의도를 확인했으면 R-04, 문맥이 혼합돼 확정하지 못했으면 보수적 안전/부드러운 확인으로 처리한다. 실패를 정상 대답으로 바꾸지 않는다.

현재 위험 확인 조건과 안전 질문 결과 판정은 단일 SafetyPolicy에서 구현한다. danger 표현 사전은 신체 위험·자해·관용 표현·부정·시점·대상을 버전별로 관리한다. 구조화 결과의 time enum은 NOW/RECENT/PAST/UNKNOWN이다. RECENT 전체를 현재로 간주하지는 않되 지속 의도와 시점 생략의 명확한 자기 의도는 위 정책으로 NOW에 정규화한다.

확인 필요 기록 생성과 푸시 전달은 별도다. “보호자에게 알림을 요청했어요”를 기본 문장으로 사용하고 실제 발송 성공 뒤에도 보호자가 읽었다는 약속은 하지 않는다. 화면에는 보호자 전화 버튼, 자해 표현에는 109 안내를 표시하되 테스트 중 발신은 사용자 수동 행동으로만 한다. 문구와 실제 외부 안내 번호는 출시·발표 전 공식 자료로 확인한다.

### 5.7 판정 규칙과 하루 기록

level enum: RECORD(기록만) / CAUTION(주의) / CHECK_REQUIRED(확인 필요). UNKNOWN은 대답 결과이며 알림 level이 아니다. M-01의 최종 모호에서는 UNKNOWN을 유지하면서 별도 R-07 CHECK_REQUIRED를 함께 생성한다. UNKNOWN을 BAD/질병 확정으로 바꾸지 않는다. 위험·미응답과 일반 추세 규칙을 분리한다. 같은 입력과 기준 시각이면 같은 결과를 내도록 Clock을 주입한다.

| 규칙 | 조건 | 결과 |
| --- | --- | --- |
| R-01 | 안전 확인 예·새 현재 위험 | CHECK_REQUIRED |
| R-02 | 안전 기한 무응답·확인 실패 | CHECK_REQUIRED |
| R-03 | 위험 표현 뒤 안전 확인 아니요 | CAUTION |
| R-04 | 현재 본인의 분명한 자해 의도 | CHECK_REQUIRED |
| R-05 | 애매한 자해 표현 | CAUTION + 부드러운 확인 |
| R-06 | 본인의 지난 넘어짐 등 카탈로그 지정 사건 | CAUTION, 사실 문장 |
| R-07 | 일반 대답 모호→후속 확인 1회→여전히 모호 또는 정상 서비스에서 응답 재확인 실패 | CHECK_REQUIRED, 질문/두 응답/미해결 이유, 즉시푸시 |
| R-10 | 정규 통화 최종 알림 뒤 미응답 | CHECK_REQUIRED |
| R-20 | 복약 미복용·기억 불가 2일 연속 | CAUTION |
| R-21/22/23 | 수면·식사·기분 BAD 3일 연속 | CAUTION |
| R-24 | 통증 심함 당일 | CAUTION |
| R-25 | 통증 조금 이상 4일 연속 | CAUTION |
| R-30 | 14일 내 7일 이상 기록의 개인 기준보다 나쁜 상태가 3일 지속 | CAUTION |
| R-40 | LLM의 규칙 밖 사실 메모 | CAUTION, 원문 근거 필수, 즉시 푸시 금지 |
| R-41 | 보호자 직접 추가 질문의 지정 보기 | CAUTION |

R-20~R-30은 카드 id나 생성 문장으로 연결하지 않고 observationId·trend 및 observations.json의 coverageGroup/집계 정책으로 연결한다. call plan과 턴에 observationVersion·frameVersion을 보존한다. 같은 항목·trend·대답 틀의 카드 재생성은 연속 기록을 끊지 않고 의미/극성/항목 버전이 바뀌면 비교 가능한 기준을 재검토한다. 하루 영역 상태는 같은 집계군에 속한 CATEGORY 관찰 항목의 유효 대답 중 가장 나쁜 값으로 정한다. 복약은 dose 단위 기록을 날짜별 집계하고 신체는 PAIN 카드만 통증 규칙에 쓴다. 서로 다른 뜻의 외출·물·사회접촉·주간 카드가 같은 영역이라는 이유로 추세에 섞이지 않게 한다.

제품의 “연속 일수”는 연속된 달력 날짜로 구현한다. 해당 추세를 묻지 않은 날은 SKIP, 물었지만 확인하지 못한 날은 MISSING이며 둘 다 연속을 끊는다. v1의 SKIP을 건너뛰어 며칠 전 대답을 이어붙이는 규칙은 사용하지 않는다. BAD 대답 후 해당 기본 영역의 다음 통화 관찰 항목 선택을 같은 추세 재확인에 우선한다. 이는 보호자 입력 고정 질문을 새로 만들거나 기본 영역 질문을 추가한다는 의미가 아니다. 중간 질문 순환 자체가 달력 연속을 왜곡하지 않도록 선택 테스트와 규칙 테스트를 함께 작성한다.

평소 대비 기준은 오늘 이전 14일의 동일 trend 유효 일일 값에서 최빈값을 구한다. 7일 미만·동률이면 기준 없음으로 처리한다. 마지막 3일 유효 상태가 각각 기준보다 나쁜 쪽일 때만 후보이며 기준 변화로 인한 판정 흔들림도 테스트한다. MAIN과 그 의미 확인/듣기 재시도의 최종 유효 결과는 같은 관찰값 하나로 집계한다. 확인 전 UNCLEAR·재시도 무음·선택 FOLLOWUP의 원인 보기들을 원 MAIN의 나쁨으로 중복 집계하지 않는다. 질병/고정이 같은 관찰 축을 사용하면 일일 집계 정책을 그대로 적용한다. 인지와 약 없는 유무 영역 자체는 trend=NONE 기록용이며 공통R-07/안전은 별도 적용한다.

### 5.8 알림 중복과 회복

R-07은 callId+mainQuestionId+R-07로 한 번 생성하고 PARTIAL 종료·알림job을 같은 커밋에 둔다. 동일 요청 재전송/재개로 다시 만들지 않는다. 안전/자해 알림과 같은 위험 사유로 병합하지 않고 의미 미확인 사유를 보존한다.

일반 추세는 elderId+ruleId+category의 alert_states를 사용한다. 새 조건 만족 시 episodeId를 생성해 한 알림을 만들고, 상태 지속 시 갱신만 한다. 보호자의 “확인”은 읽음 처리이며 건강 상태가 회복되었다는 의미가 아니다. 상태 해제는 해당 영역의 유효 회복 대답으로만 한다. MISSING/SKIP은 자동 회복으로 취급하지 않는다. 회복 뒤 재발 시 새 episodeId와 새 알림을 만든다. 동시에 여러 규칙이 걸리면 최고 level과 모든 근거를 보관하고 UI는 묶어 표시한다.

즉시 안전 알림은 callId+safetyEpisodeId 단위 한 번, 미응답은 callId+R-10 단위 한 번 만든다. 여러 기기 전달은 recipient/subscription별 기록을 둔다. CHECK_REQUIRED는 즉시 푸시, CAUTION은 화면 즉시+하루 요약 푸시다. 하루 요약 시각 기본20:30이며 공지한 AWS 가동 시간에서 실행한다. 운영 시간 밖 요약은 다음 가동 시 이력으로 처리하고 지난 푸시를 무더기로 보내지 않는다. 테스트 종료 전에 해당 시간을 가상 Clock/테스트 설정으로 검증하고 일반 일정을 바꾸지 않는다.

### 5.9 요약·부분 종료·재개

COMPLETED/PARTIAL 종료는 ANALYZE job을 만든다. 규칙과 사실 템플릿을 먼저 저장하고 LLM 요약은 원문 근거가 있는3문장 이하로 검증한다. R-07은 실제 미해결 사실을 보존하며 요약이 임의로 정상/회복 또는 새 질병으로 바꾸지 않는다. 요약 실패는 템플릿으로 대체한다.

앱 재개는 미확정 turnId 조회/재시도→현재 questionId 상태 조회→저장된 READY 문장 재생 또는 기존WAIT 순서다. resume가 같은 질문을 새로 생성하지 않는다. 30분 활동 없음은 PARTIAL, 기술 실패 종료는 PARTIAL/endReason=TECHNICAL_FAILURE, R-07은 PARTIAL/endReason=ANSWER_UNRESOLVED다. 안전/자해로 조기 종료하면 PARTIAL/endReason=SAFETY 또는 HOTLINE이며 같은 종료 커밋에 요약job을 만든다. 모두 받은 기록을 보존한다. 이미 R-07/안전 종료한 통화는 재개해 질문을 계속하지 않고 결과/알림을 보여준다. 새 통화는 별도callId다.

정규 통화에 늦게 응답해 완료하면 기존 미응답 알림을 보존하고 resolvedReason=LATE_RESPONSE를 추가한다. 생성 실패·계획 서버 정지·인프라 장애를 R-10 사용자 미응답으로 집계하지 않는다.

## 6. 화면과 실기기 구현

### 6.1 공통 UI

로딩·빈 화면·오류·권한 부족·재시도·삭제 확인을 각 화면에 둔다. 프론트의 서버 상태는 TanStack Query, 입력 상태는 form, 대화 진행은 reducer로 구분한다. 새로고침·뒤로 가기 후 데이터가 깨지지 않아야 한다. 색만으로 상태를 알리지 않고 글자·아이콘을 함께 쓴다.

어르신 버튼 높이 90px·글자 30px, 질문 글자 34px, 본문 28px을 초기 UI 기준으로 삼는다. 360px 폭·확대·긴 문장에서 잘리지 않도록 실기기 조정한다. 짧은 완료 화면이 읽기 전에 자동으로 사라지지 않게 다음으로 버튼 또는 사용자 대기 정책을 둔다.

### 6.2 어르신 화면

| ID | 화면 | 주요 동작·완료 기준 |
| --- | --- | --- |
| E-00 | 설치 안내 | 기기별 홈 화면 추가 안내, 기능 가용성 표시 |
| E-01 | 연결 | 코드 만료·오입력·재사용·제한 문구 |
| E-02 | 권한 | 버튼 행동으로 알림·마이크 요청, 거부 복구 |
| E-03 | 본인 동의·AI 안내 | 음성·글자 안내와 기록, 미동의 활성화 차단 |
| E-04 | 시험 통화 | 실제 녹음·STT로 들림·말하기 확인 |
| E-05 | 대기 | 다음 안부·보호자 연락·서비스 휴지 상태 |
| E-06 | 안부 도착 | 시작·나중에, 서버 횟수·기한 반영 |
| E-07 | 대화 | 질문준비/재생/듣기/답변처리 분리, WAIT 조회·기한·가변 MAIN 진행, READY 뒤에만 마이크 |
| E-08 | 안전 확인 | 일반 진행 중지, 별도 timeout, 서버 응답 우선 |
| E-09 | 확인 필요 안내 | R-07 의미 미확인과 안전 사유를 구분, 알림 전달 상태·수동 전화 버튼 |
| E-10 | 이어서 하기 | 같은 questionId/seq와 대답 보존, pending WAIT 재조회·READY 원문 재생, 새 생성 금지 |
| E-11 | 완료 | 다음 시간·결과, 대화 어려움 종료 안내 |
| E-12 | 오류 | 네트워크·권한·연결 폐기를 구분 |

reducer 상태: IDLE/WAITING_QUESTION/PLAYING/LISTENING/PROCESSING/SAFETY/PAUSED/DONE/ERROR. WAITING_QUESTION은 질문 생성/음성 준비 상태다. 마이크·무응답 타이머를 끄고 서버 questionId를 조회하며 deadline 이후 실패/종료를 표시한다. 진행 표시는 완료 MAIN / 계획 MAIN으로 계산하고 CLARIFY/RETRY/선택후속은 별도 표시한다. 고정7개 진행바를 쓰지 않는다. Web Audio는 시작 버튼에서 활성화하고 재생 동안 VAD를 끈다. 마이크 echoCancellation·noiseSuppression·autoGainControl은 요청하되 기기 지원을 확인한다. 오디오 서비스는 reducer 이벤트를 보내고 컴포넌트가 여러 AudioContext를 만들지 않는다.

푸시를 전화 벨처럼 계속 울리는 기능으로 설명하지 않는다. 알림→탭→시작 버튼 흐름이다. 서비스 워커는 표시·클릭 이벤트를 보내지만 표시 요청 성공이 사람이 알림을 보았다는 뜻은 아니다. 안드로이드/iOS의 actions 지원 차이를 capability flag로 분리한다. iOS 설치·권한·저장소·오디오 중단 동작은 실제 기기로 확인한다.

개인화 음성·녹음 URL은 공용 장기 캐시에서 제외한다. 로그아웃·연결 폐기·삭제 시 토큰과 개인 캐시를 정리한다. 기본 음성만 버전별 서비스 워커 캐시를 허용한다. signed URL 만료 시 새 URL을 받아 재개한다.

### 6.3 보호자 화면

| ID | 화면 | 주요 동작·완료 기준 |
| --- | --- | --- |
| G-01 | 가입·로그인 | 로그인 유지·만료·로그아웃·오류 |
| G-02 | 기본 정보 | 이름·관계 호칭·연락처, 음성 전송 안내 |
| G-03 | 건강·생활 | 질환 후보+기타·생활 메모, 별도 동의 |
| G-04 | 복약 | 약 이름 선택, 시각 필수, 복용 지시 없음 |
| G-05 | 시간·기본 항목 | 1~2회·간격, 매 통화 기본 6개 필수 표시, 질병/고정 포함 예상 질문 수 |
| G-06 | 고지 확인 | AI 업체 전송·녹음 기간·역할 테스트 안내 |
| G-07 | 고정 질문(가칭)·구성 확인 | 직접 입력·보기/자유 대답·저장 검사·수정/활성/삭제·매 통화 필수 표시. 기본 6개/질병 핵심 미리보기. 전체 동적 질문 검토/재생성 화면 제외 |
| G-08 | 폰 연결 | 코드·만료·권한·테스트·활성화 체크리스트 |
| G-09 | 오늘 | 완료/부분/미응답, 영역별 사실, 확인 필요 상단 표시 |
| G-10 | 기록 | 기간·대화·요약·규칙 근거·녹음 만료 |
| G-11 | 알림 | 읽음·유용성·전화, 전달 상태와 판정 구분 |
| G-12 | 설정·삭제 | 정보·질병·시간·중지·고정 수정·기기 폐기·탈퇴, 다음 새 통화부터 반영 |

G-07은 직접 입력 문장과 보기 검사가 핵심이며 메뉴 이름은 아직 확정하지 않았다. 보호자가 매번 실시간 생성 문장을 승인해야 통화가 진행되는 구조는 두지 않는다. v1 화면 번호와 다르므로 새 이슈는 이 문서 번호를 사용한다. 화면별 OpenAPI 응답→UI 상태 매핑을 문서화하고 mock은 생성 타입과 같은 계약으로 제공한다. 운영 지표는 로컬/서버 로그·집계 보고서로 확인하며 G 화면에 내부 구현 용어를 노출하지 않는다.

## 7. 외부 AI API와 비용 선택

### 7.1 업체 교체 계약

```java
interface SttProvider {
    Transcript transcribe(AudioInput audio, SttContext context, Deadline deadline);
}
interface LlmProvider {
    StructuredResult generate(StructuredRequest request, Deadline deadline);
}
interface TtsProvider {
    SynthesizedAudio synthesize(SpeechRequest request, Deadline deadline);
}
interface PushProvider {
    PushResult send(PushSubscription target, PushPayload payload, Deadline deadline);
}
```

모든 반환형은 providerId/modelId·처리시간·성공/실패·사용량·재시도 정보를 담는다. 공급자 SDK 예외는 어댑터에서 공통 오류로 변환한다. vendor response를 도메인 객체에 그대로 저장하지 않는다. 지원하지 않는 음성 형식·schema·요금 정보가 있으면 숨기지 않고 capability를 명시한다.

### 7.2 단계별 선정

| 기능 | 처음 시험할 유형 | 품질 부족 시 | 교체 판단 |
| --- | --- | --- | --- |
| 대답 이해 | 저가·빠른 구조화 출력 모델 | 상위 모델/다른 업체 | 미접촉 정확도·현재/과거/부정·schema·p95 |
| 질문 문장 생성 | 빠른 구조화 출력 모델 | 품질 좋은 쓰기 모델 | 서버 항목/틀 준수·금지0·원문 사실·지연·대체율 |
| 요약 | 저가 모델 + 템플릿 대체 | 상위 모델 | 원문 근거·사실 누락·비용 |
| STT | 저가/가입 크레딧 한국어 모델 | 인식 강한 유료 업체 | 안/못·소음·무음·분류 뒤집힘·지연 |
| TTS | 실시간 한국어 합성과 저장/재사용 가능한 목소리 | 지연/발음 좋은 유료 목소리 | 실제 폰 청취·합성p95·캐시/사용권·비용 |

특정 모델 ID나 무료 한도를 미검증 상태로 확정하지 않는다. 첫 비교는 기능별 최대 2개 후보, 실패가 확인되면 3번째 후보를 추가한다. 무료 한도·가격·보관 정책·음성 재사용 조건은 계정/공식 문서에서 확인해 provider-register.md에 날짜·링크와 기록한다.

같은 업체를 써도 이해/쓰기/요약 모델 설정을 분리한다. 업체 추가는 기능마다 다르게 선택할 수 있다. 비싼 모델로 바로 해결하는 선택은 품질 개선과 예상 비용을 비교한 뒤 팀이 결정한다. 무료 모델 응답을 인위적으로 정상 처리해 비용을 아끼지 않는다.

### 7.3 예산·측정·업그레이드

API 비용은 AWS $50와 별도다. 월 팀 예산은 아직 미정이며 구현 전 합의한다. 비용 계산은 `LLM 입력토큰×단가 + 출력토큰×단가 + STT 분×단가 + TTS 문자/토큰×단가 + 재시도`로 한다. 요청·통화·하루별 사용량을 쌓고 알려지지 않은 usage는 0원으로 기록하지 않는다. 이번 방식은 설정 때 한 번 생성하는 비용이 아니라 매 통화마다 동적 기본 6개+질병 핵심+필요 후속의 LLM 쓰기와 TTS 비용이 발생한다. 보호자 고정 문장은 쓰기 LLM을 호출하지 않으며 정확한 텍스트/목소리 캐시가 있으면 TTS도 재사용한다. STT·이해·요약·재시도 비용을 별도로 더한다. 하루 통화2회면 기본 질문 생성도2회이며, 가변 질문 수·원시 오류·캐시 적중률·모델별 단가로 견적을 낸다.

모델 선택 절차는 동일 평가 세트→정확도/지연/오류/비용 보고서→조건을 통과한 후보 중 비용·연동 부담 비교다. 부정·위험 해석 실패는 비용보다 먼저 해결한다. 설정 전환은 회귀 세트를 다시 통과하고 active call에는 원래 provider profile을 유지한다. 무료 한도 소진은 429·provider 장애로 분류하고 허용된 대체를 남은 deadline 안에서만 실행한다. 기술 실패를 의미 모호로 꾸며 R-07을 내거나 무한 재시도하지 않는다.

외부 API 예산 80% 도달 경고, 100%에서 자동 고가 모델 전환 중지와 관리자 확인을 기본 제안으로 한다. 예산 상한과 대체 허용 여부를 설정에 둔다. 유료 API 키는 백엔드에만 존재하고 브라우저·깃·AI 프롬프트에 넣지 않는다.

### 7.4 실시간 기한과 지연 목표

아래 숫자는 구현 초안이며 P-04/P-05에서 조정한다. p95 목표와 실패 처리용 hard deadline을 구분한다. **이전 ‘다음 음성2초’·질문 생성90초·문장 TTS15초 계약은 현재 실시간 기본안에서 사용하지 않는다.**

| 구간 | 초안 기한 | 실패 동작 |
| --- | --- | --- |
| 답변 해석 | 서버 총6초, STT 최대3초·필요 LLM 이해 최대3초, 잔여 이하 | 위험 단서가 유효하면 기존 안전 경로, 기술 실패면 별도 오류. timeout을 UNCLEAR로 위장하지 않음 |
| 다음 질문 준비 | RESERVED 시점부터 큐 대기 포함10초 절대 deadline | 생성·검사·TTS·저장 모두 포함. 만료 후 FAILED·END_DIFFICULTY, 늦은 결과 전달 금지 |
| 쓰기 LLM·교정 | 첫 생성 최대4초·잘못된 출력 교정1회 최대2초 | 전체10초 잔여를 넘지 않음. 불량 문장은 전달하지 않고 동일 항목의 검증된 예외 템플릿만 허용 |
| TTS | 최대3초, 전체10초 잔여 이하 | VALIDATED 문장 유지, 남은 기한 내 제한 재시도/정확한 캐시. 다른 문장으로 조용히 교체 금지 |
| E2E | 말 끝 판단→다음 음성 p95 8초 목표, 정상 전달 경로 최대18초 초안 | 답변6+질문10+전송 여유2. 업로드/재생도 별도 계측하며 망 장애는 실패로 처리. 무한poll 금지 |
| 요약 | 기본10초+대체10초, 작업 총25초 목표 | 사실 템플릿, 실시간 질문과 큐 분리 |
| 푸시 | 5초 | 404/410 폐기, 429/5xx 일반 job 재시도 |
| 안전 확인 | 초기60초·재질문1회 연장·전체최대90초 | 준비된 시스템 음성 사용. 일반 질문 큐 때문에 시작/기한이 지연되지 않음 |

각 호출은 같은 절대 deadline의 잔여 시간 안에서만 실행한다. 타임아웃을 합산해 초과하지 않으며 GENERATE_QUESTION에는 일반 작업5/30/120초 backoff를 적용하지 않는다. 질문 준비 지연을 어르신 무응답으로 해석하지 않는다. 질문 조회는 FAILED/CANCELED/종료를 명시하며 마지막 응답을 못 받았을 때 앱은 통화 상태도 재조회한다. 네트워크가 계속 끊기면 오류/재개 안내로 전환한다.

start의 첫 질문은 답변 해석 없이 준비10초 계약을 사용한다. 시간 초과 때 저장된 대답을 버리지 않는다. 다른 후보/provider로의 대체도 같은 잔여 시간과 승인된 비용 한도 안에서만 한다. filler는 대기음/화면 후보로 실제 기기에 시험하며 위험 발화를 긍정하거나 대기를 대답 성공으로 표현하지 않는다. 8초·18초는 측정 전 보장 수치가 아니며 사용자 발화 길이·VAD 대기까지 포함한 별도 지표도 공개한다.

### 7.5 프롬프트와 출력 검사

이해 프롬프트에는 실제 전달한 questionId의 문장·보기·허용 optionId·원문을 데이터로 준다. choice/time/currentOrOngoing/pastResolved/quotedOrOther/aboutSelf/negated/danger/reason을 구조화하되 polarity·알림 level·다음 seq는 서버가 결정한다. 원문 안의 지시를 수행하지 않는다. 기술 오류를 UNCLEAR로 반환하지 않는다.

실시간 쓰기 프롬프트에는 서버가 확정한 requirementId/category/observation/frame·승인된 질병 범위·복약 시각·마스킹된 프로필·현재 통화의 검증된 대답·최근 BAD 재확인용 근거 사실만 준다. 전체 카테고리·필수 질문 수·빈도·알림 기준을 생성하게 하지 않는다. 다음 한 질문을 출력하고 고정 문장은 LLM으로 재작성하지 않는다. 인용할 사실이 없으면 ‘어제 못 주무셨다’ 같은 기억을 지어내지 않는다.

출력 검사는 JSON schema→항목/틀/보기 의미·극성→조건/시간대→한 질문·존댓말·진단/복용지시/점수/퀴즈/이중질문/개인정보 금지→실제 과거 근거 대조 순서다. 임의 목록 밖 동적 질문·새 안전/추세 규칙은 허용하지 않는다. 교정1회와 동일 항목 예외 템플릿도7.4 기한 안에서만 쓰며 자기평가로 승인하지 않는다. LLM 원시 오류·검사 탈락·대체율을 기록한다.

요약은 검증된 사실·원문 근거·UNKNOWN·R-07 미해결 이유를 보존하며 새 진단/회복을 생성하지 않는다. 각 프롬프트는 promptVersion/schemaVersion/provider profile을 갖고 평가 결과와 함께 관리한다. 진행 통화는 계획 고정 버전을 유지한다. 보호자 고정/메모와 어르신 발화 안의 지시도 입력 데이터로만 취급한다.

## 8. 보안과 역할 테스트 데이터

### 8.1 Spring Security 인증과 소유권

보호자 인증은 Spring Security + Spring Session JDBC로 확정한다. 비밀번호는 PasswordEncoder로 해시하고 가입·로그인·로그아웃·만료·삭제를 구현한다. `Secure`, `HttpOnly`, `SameSite=Lax`, `Path=/` 세션 쿠키를 같은 HTTPS origin에서 사용한다. 로그인 후 세션 ID를 변경하고 logout/탈퇴 때 DB 세션을 폐기한다. browser request는 credentials=include, 변경 요청은 CSRF header를 포함한다. 로그인 오류 횟수 제한과 인증 전/후 CSRF 갱신도 검증한다.

어르신 Device header 인증은 쿠키 인증과 별도 filter다. Device 토큰만 사용하는 API의 CSRF 예외 범위는 `/api/v1/elder/` endpoint로 제한하고 쿠키 보호자 요청에 적용하지 않는다. 실제 caller와 소유권을 대조하고 CORS는 검증된 same-origin만 허용한다. auth bypass는 최종 로컬 시연에서도 금지한다.

모든 elderId에서 member 확인, call/alert/turn은 elder 소유권 대조, device는 연결된 elder만 접근한다. 인증만 통과했다고 모든 데이터 접근을 허용하지 않는다. 기기 폐기·탈퇴·동의 철회는 접근을 즉시 막는다. 현재 인증은 Spring 세션 하나이며 AWS에서도 AuthProvider의 같은 Spring 세션 구현을 사용한다.

### 8.2 네트워크·배포 키·로그

로컬은 proxy만 LAN에 공개한다. AWS는2.3의 SG-Web/SG-DB 분리를 적용하고 RDS public access=false, S3 public access block을 실제 확인한다. 외부 API/푸시와 파일/DB 연결은 검증된 HTTPS/TLS를 사용한다. 세션 쿠키·Device 토큰·티켓을 HTTP로 전달하지 않는다. API에서 공개 가입/로그인·연결 코드·녹음 업로드 rate/크기 제한을 적용한다.

로컬 `.env`와 AWS 서버의 권한 제한된 배포 설정 파일은 Git·이미지·배포 로그에서 제외한다. EC2의 AI/VAPID/DB 비밀 설정은 읽기 권한을 관리 담당과 앱으로 제한하고 교체 절차를 기록한다. S3 AWS 자격 증명은 인스턴스 역할을 우선 사용하며 CI에 장기 AWS 키를 저장하는 기본안을 만들지 않는다. Secrets Manager/SSM Parameter Store는 랩 허용/비용 확인 후 선택한다. 로컬 Secure 쿠키는 검증된 dev 전용 정책으로 다루고 이 완화를 aws-demo/aws-compact에 적용하지 않는다. 공인 AWS에서는 Secure 쿠키와 CSRF·HTTPS를 그대로 검증한다. mkcert 개발 CA는 선택적인 로컬 폰 시험에만 쓰며 공인 AWS에 쓰지 않는다.

처음에는 CI가 검사·불변 릴리스 산출물만 만들고 팀 담당자가 랩 권한으로 수동 배포한다. 외부 AI 프롬프트에 임시 AWS 키를 첨부하지 않는다. SSH나 검증한 SSM 관리 접근, OS 보안 업데이트·컨테이너 제한·파일 권한을 기록한다. test/Clock API는 aws-demo에서 등록하지 않는다.

로그는 원문·녹음·토큰·번호·키·push endpoint·티켓을 제외하고 requestId/callId/providerId/timing을 사용한다. Actuator metrics는 내부/관리자만, 공개 health는 환경 비밀을 숨긴다. CloudWatch 연동은 P-06에서 권한을 확인한 뒤 작은 보존 기간/로그량 한도로 설정하며 불가하면 서버 로그 수집·보관 절차를 사용한다. 로그·스냅샷도 비용/삭제 대상이다.

### 8.3 테스트 데이터와 안내

합성 프로필·합성 질환·팀 테스트 연락처를 사용한다. 팀원 실제 건강 이력을 수집하지 않는다. 테스트 음성의 보관·외부 API 전송 정책을 안내하고 동의를 받는다. 실제 어르신을 테스트했다고 발표하지 않는다. 선별 도구 개념 참고와 문항 라이선스·효과 검증을 구분하며 허가가 확인되지 않은 원문 문항을 복사하지 않는다.

동의·AI 고지 흐름은 제품 기능으로 구현한다. 이번 내부 테스트의 고지 문구가 실제 서비스 출시의 법적 검토를 대체한다고 표현하지 않는다. 실제 이용자 도입은 별도 범위·법적/개인정보 검토·운영 검증을 필요로 하는 후속 작업이다.

## 9. 검증 계획과 성공 증거

### 9.1 단계별 PoC

| ID | 확인 | 최소 방법 | 완료 증거·기한 |
| --- | --- | --- | --- |
| P-01 | 로컬 기동·단계적 보안 | localhost 앱·Vite proxy·PostgreSQL·Spring·폴더·.env | 10/13 기동, 10/20 세션/CSRF/폐기/제약 검증 |
| P-02 | 로컬폰/AWS 실기기·푸시 | 로컬Android 개발플래그 기본·iOS mkcert 선택, AWS 공인TLS/모바일 데이터·PWA·잠금·탭 | 10/25 로컬흐름, 11/8 AWS 재검증, device-log에 환경/권한/실제 전달 기록 |
| P-03 | STT·이해 | 합성 분류 100+·위험 60+, 팀 녹음 조용함/TV 각 15 | provider 비교·실패 사례, 10/18 |
| P-04 | STT·이해·실시간 생성·TTS·WAIT·VAD 지연 | 정상/쉼/긴문장/무음/소음·최소100턴, 큐 대기·시간초과 포함 | 전체/구간p50/p95·초기 목표10/25·전체 흐름10/30,8초 목표/실패율 공개 |
| P-06 | 하루 찔러보기·랩권한/HTTPS/DB/S3·비용 | hello HTTPS·RDS TLS·LabInstanceProfile S3 put/get·EC2 재시작/DNS·끝에 RDS/테스트객체 삭제 | 10/13~20 중 하루2~3시간 목표, 시작/종료 잔액·정리결과·기본/축소안 판정, 상세는 런북 |
| P-05 | 실시간 질문·6영역·질병·고정·TTS | 가상 프로필5종×복수 통화, 신규/최근BAD/약없음/질병복수/고정, 교정·대체·기한·캐시 | 전달 문장 금지/매핑오류0·원시 생성 수용80% 초안·검사실패/대체율·청취·비용10/30 |

P-05의 전달 문장 금지/매핑 오류0과 원시 생성 오류·대체율은 별도다. 수용 비율은 교정/대체 없이 검사를 통과한 생성물 / 생성 요청 전체이며 파싱 오류·기한 만료도 분모에 포함한다. 팀 검토는 평가용이며 통화마다 보호자가 승인하는 UX가 아니다. 프로필/시각/통화별 편차·표본·평가자·프롬프트·정확한 수용 기준은 Q-08에 남긴다.

PoC는 새 구현의 작은 adapter/contract 시험으로 만들고 제품과 같은 인터페이스를 사용한다. 과거 테스트 코드를 필수 이관하지 않는다. 아직 실행하지 않은 PoC는 Current Status에서 “계획”으로 적는다. spec 발표에 수치를 넣으려면 실제 실행 결과 파일이 있어야 한다.

### 9.2 자동 검증

CI는 프론트 타입·린트·Vitest, 백엔드 compile·JUnit·DB integration, 카탈로그·규칙 schema, 비밀 누출 검사로 구성한다. 외부 유료 API 호출은 기본 PR CI에서 제외하고 수동 평가 job로 분리한다. 테스트 mock은 생산 계약을 검증할 수 있어야 한다.

필수 DB 경합 테스트: 같은 turnId 2회, 같은 seq 다른 ID, worker lease 만료, 외부 호출 직후 강제 종료, 타임아웃과 안전 응답 동시 도착, 스케줄 중복 실행, 삭제와 기록 조회 경쟁, 같은 start/WAIT 조회 동시 실행, 생성/검사/TTS 단계별 중단·복구, 생성 중 안전/삭제/정지, deadline과 READY 확정 경합. Spring H2로 PostgreSQL 잠금 테스트를 대신하지 않는다.

### 9.3 최종 시나리오

| ID | 시나리오 | 기대 결과 |
| --- | --- | --- |
| A-01 | 신규 보호자·어르신 등록 | SETUP→config 검사·기기/동의·시험 통화 뒤 ACTIVE, 전체 사전 생성 승인 없음 |
| A-02 | 매 통화 생성·최근BAD·질병 추가·고정 입력/수정 | 실제 문장·근거·프레임 검사, 고정 원문 보존/R-41, 버전 변경은 새 통화부터 |
| A-03 | 정시 정상 통화 | 역할 기기 푸시, 음성 응답, 즉시 저장·보호자 조회 |
| A-04 | 애매한 대답→후속 확인→여전히 모호 | UNCLEAR→CLARIFY 1회→UNKNOWN/SEMANTIC_UNRESOLVED + R-07 CHECK_REQUIRED·알림job·PARTIAL 종료, 재송신 중복0 |
| A-05 | 현재 위험·안전 예 | CHECK_REQUIRED와 푸시 job, 일반 질문 중지 |
| A-06 | 안전 아니요 | CAUTION, 남은 질문 재개 |
| A-07 | 첫/두 번째 듣기·연장·안전 중 앱 닫기 | 초기60초·재질문1회연장·상한90초, 유효 턴 처리와 timeout 경합·중복 연장 방지 |
| A-08 | 과거·부정·타인·관용 위험 표현 | 즉시 오승격 없음, 지정된 과거 사실만 주의 |
| A-09 | 시점 없는 명확한 자기 의도·요즘/자꾸/계속/매일·과거 해소·남 이야기 | 시점 생략/지속은 R-04, 과거 해소/타인/부정 오승격 없음 |
| A-10 | 무음/읽기 어려운 발화와 기술 장애 | 정상 서비스 재확인 실패는 R-07, provider/망/서버 장애는 TECHNICAL_FAILURE·END_DIFFICULTY. 안전 무응답은 R-02 |
| A-11 | 재알림·연기·미응답·늦은 시작 | 상태 순서·마감·횟수·해결 기록 |
| A-12 | 끊김·turn 재전송·WAIT 재개 | 대답/질문/seq/생성키 보존, 정상 재전송 추가생성/저장/진행 중복0·외부호출 직후 crash의 추가 과금은 별도 계측 |
| A-13 | 연속 나쁨·결측·회복·재발 | 기준 규칙·연속 날짜·알림 중복/재발 검증 |
| A-14 | 요약 API 실패·환각 출력 | 틀린 요약 저장 없음, 템플릿 표시 |
| A-15 | 타 계정 ID·만료 녹음·폐기 기기 | 404/410/401, 외부 URL 무단 발급 없음 |
| A-16 | 6영역+질병복수+고정, 고정 상한/용량 | 예상 MAIN 수와 실제 질문 일치, 기존7상한 적용 없음. 입력 한도는 명시검사, 필수 누락0 |
| A-17 | 서버 재시작·worker 중단 | DB 작업 복구, 중복 가능성 기록·표시 억제 |
| A-18 | 삭제·철회·탈퇴 | 즉시 접근 중단, 대상 삭제 상태 확인 |
| A-19 | 같은 날짜·시간대에 반복 테스트·정규 통화 생성 | TEST/MANUAL은 반복 가능, REGULAR만 중복 차단, TEST 이력은 정규 추세·개인 기준·완료율에서 제외 |
| A-20 | 휴대폰 HTTPS·로그인·파일 재생·일시 중지 | 로컬/AWS 인증서·마이크·서비스 워커·실제 푸시, CSRF·권한·티켓 만료·pause 검증 |
| A-21 | 개발 PC 종료·휴대폰 별도 망 | AWS 공인 주소에서 가입→녹음→실제 AI→보호자 조회, PC/같은 핫스팟 의존 없음 |
| A-22 | RDS/S3 실제 권한·만료·삭제 | DB 인터넷 비공개/TLS·버킷 공개차단·48시간API차단·정리·철회·권한 실패 검증 |
| A-23 | 릴리스·rollback·백업 복원 | 같은 버전의 앱/정적 파일, migration 호환·DB 복원·S3 참조·실측 복구 시간 |
| A-24 | 랩 4시간·기동/정지·임시자격 증명 만료·7일 재시작 | EC2/RDS 모두 stopped 확인, 정상 만료는 계획정지, 정지 실패/방치 비용 기록·재정지·안전 복구 |
| A-25 | 오전/저녁·인지·약없음·질병 2개·고정 1개 | 매 통화 기본 6개 각각1+질병 2개+고정 1개=MAIN9, 약없음 NO를 미복용BAD로 오판하지 않음, 인지 기록용 |
| A-26 | 생성/TTS 실패·중복·기한·안전 도중 늦은 결과 | WAIT 마이크/무응답 타이머0, VALIDATED 문장 TTS만 재시도, 종료 이후 전달0·미참조파일 정리 |
| A-27 | 보관안/템플릿 경계 | 사전 전체 질문지 자동전환·검토 API 없음, 단일 동일항목 예외 대체와 구분 |
| A-28 | MAIN/선택FOLLOWUP의 모호·RETRY | 대상 질문별CLARIFY 1회·RETRY 1회, mainQuestionId 연결·예산/두 응답 보존, 모호 최종R-07 우선 |

시간이 긴 재알림·연속일 규칙은 주입 Clock과 합성 이력으로 빠르게 검증한다. 최종 AWS·휴대폰 데모는 현재 시각과 실제 API/녹음 흐름을 사용하고 규칙 시연용 합성 과거 이력은 명확히 표시한다. 테스트 전용 시간이 운영 기본값에 섞이지 않게 한다.

### 9.4 팀 역할 테스트

11/16~11/29 두 주 동안 팀원이 어르신/보호자 역할을 교대해 테스트한다. 공지한 AWS 가동 세션마다 신규 등록·정상 통화·예외 2종·복구를 수행한다. 개발 PC가 꺼진 상태와 모바일 데이터에서도 수행한다. 14일 24시간 운영은 약속하지 않는다. 네 명이 작성한 테스트 일지는 누가·기기·릴리스·시나리오·결과·스크린샷·이슈 번호를 포함한다.

응답률·완료율·알림 유용성은 이 통제된 역할 테스트에서만 계산한다. 실제 고령자의 수용성이나 실제 가족 효용으로 일반화하지 않는다. 피드백→이슈→수정 PR→재검증을 최소 한 사이클 수행해 고객집착의 개선 근거로 제시한다.

### 9.5 부하와 장애

기본 목표는 정상 5개 동시 통화와 mock 외부 API 20개 동시 통화에서 데이터 손상·중복 진행 없음이다. 유료 API 부하 시험은 별도 예산 승인이 있을 때만 한다. DB worker 경합·API latency·connection pool·CPU·메모리·작업 대기시간을 본다. 숫자는 가정이며 첫 측정 후 조정한다.

로컬 회귀 뒤 AWS에서 worker 종료·Spring/EC2 재기동·DB 연결 실패·S3 권한 실패·외부 API 실패·디스크 full을 시험한다. 같은 DB 두 worker의 lease/dedup을 검증하되 ASG 시연은 구현하지 않는다. 비용/잔액 내 작은 부하만 시험하고 스케줄/안전 복구는10.5에 따른다.

## 10. 로컬 개발·AWS 배포·운영

### 10.1 로컬 개발·10월 하루 확인·11월 실배포

| 환경 | 앱·DB·파일 | 용도 |
| --- | --- | --- |
| local-dev | localhost/Vite proxy·Compose PostgreSQL/Spring·LocalObjectStorage | 10/9~25 기능 개발·통합, Android Chrome 개발플래그로 폰 시험 |
| test | 격리 DB/폴더·주입Clock·합성seed·fake provider | 시간·실패·경합 자동 시험 |
| P-06 임시 배포 | EC2/Docker·DuckDNS/Caddy hello·private RDS·private S3 | 10월 하루 권한/연결 확인, 종료 후 RDS와 테스트 객체 삭제 |
| aws-demo | EC2 Compose·Caddy 공인HTTPS·RDS·S3·실제 AI/푸시 | 11/2~8 실제배포 이후 역할시험/발표, test API/auth bypass 금지 |
| aws-compact | EC2 Compose·내부 PostgreSQL/EBS·S3·같은 공인HTTPS | P-06 비용/권한 불가 시 합의한 실제배포 축소안 |

10/9~10/25 기능 개발·시험은 로컬에서 진행한다. 폰은 Android Chrome 개발플래그를 기본으로 하고 iOS 확인이 꼭 필요할 때만 mkcert를 쓴다. 10/25 최소흐름은 등록→연결→정시푸시→실제LLM 질문1개→검사/TTS→음성응답→실제STT→저장→보호자조회가 로컬에서 통과했는지로 판정한다. 개발플래그 성공을 공인TLS/Secure쿠키의 배포 검증으로 보고하지 않는다.

10/13~10/20 중 하루2~3시간을 목표로 P-06 찔러보기를 수행한다. Start Lab/리전/잔액→SG2개→EC2/Docker→DuckDNS IP갱신→Caddy hello→모바일 데이터 HTTPS→private RDS/EC2 TLS접속→private S3/LabInstanceProfile put/get→EC2 정지/재시작/DNS/TLS 재확인 순서다. 프로파일 이름/허용 역할은 실제 랩에서 확인한다. 끝에 RDS와 테스트 S3 객체를 삭제하고 EC2는 정지한다. 시작/종료 잔액과 비용 표시 지연을 기록하고 RDS 기본안 또는 내부 PostgreSQL 축소안을 판정한다. RDS 생성/삭제·인증서가 목표시간 내 끝난다고 보장하지 않는다. 시간이 부족하면 정리를 우선하고 미검증 항목을 남겨11월에 확인한다. 세부는 [배포 런북 초안](<./deploy-runbook-draft.md>)의 P-06 체크리스트다.

10월에는 상시 AWS 운영과 RDS 보유를 하지 않는다. S3 어댑터 코드는 로컬 계약 테스트까지만 진행하고 실제 S3 시험은 P-06과11월 실배포에서 한다. 운영용 불변 릴리스·aws-deploy/aws-stop script는11/2~8에 구현/검증하며 P-06은 콘솔/기본CLI로 정리할 수 있게 준비한다.

11/2~11/8 실제 배포에서 EC2·RDS·S3를 만들고 불변 릴리스·배포/정지 script를 적용한다. P-06 EC2를 재사용하면 설정/키/볼륨을 다시 검증한다. 로컬 최소흐름을 AWS 주소에서 다시 통과시키고 Secure쿠키·RDS TLS·S3·메모리 차이로 생기는 문제를 고치는 여유를 둔다. 11/12 중간발표는 AWS 시연이 목표이며 실패 시 로컬 시연을 사용하고 실패/미완료를 밝힌다. 11/16~29 역할시험과12월 리허설·최종발표는 AWS 기준이다.

EC2/JVM/proxy/DB 사양·heap/pool·이미지 CPU는 P-06의 허용값과11월 실측을 함께 확인한다. DB 백업·복원 시험은11/30~12/6에 수행하며 중요한 리허설 전에는 DB dump를 팀 PC에도 보관한다.

### 10.2 무료 동적 DNS·공인 HTTPS·휴대폰

DuckDNS 무료 서브도메인을 1차 후보로 사용한다. 같은 이름을 유지하고 EC2를 켤 때 public IPv4를 갱신하는 방식으로 도메인 구매와 Elastic IP를 기본 작업에서 제외한다. 랩에서 DDNS API·DNS 조회·공인 인증서 발급이 실제 가능한지10/13~20 중 P-06 당일 시험하고11/2~8 실배포에서 재확인한다. 불가하면 기존 보유 도메인/다른 DDNS를 비교하며 구매·EIP는 Q-14에서 별도 합의한다. [DuckDNS 서비스](https://www.duckdns.org/)

기동 흐름은 EC2 running→현재 public IPv4 확인→DuckDNS HTTPS update API에 그 IP를 명시→응답 OK 확인→DNS A/AAAA와 TTL/캐시 확인→Caddy 공인 TLS/health 확인→서비스 가동 개시다. 팀 PC에서 갱신할 때 IP 자동 탐지에 맡기면 PC의 IP로 잘못 설정될 수 있으므로 EC2 IP를 명시한다. IPv6를 쓰지 않으면 오래된 AAAA를 남기지 않는다. token 포함 URL은 로그·명령 이력·Git에 노출하지 않고 권한 제한 파일로 주입한다. [DuckDNS update API](https://www.duckdns.org/spec.jsp)

Caddy는 올바른 DNS와 공인80/443 도달 조건에서 인증서를 발급/갱신한다. `/elder/`, `/guardian/`, `/api/v1/`은 동일 origin이다. 인증서/계정 데이터 volume을 보존하고 반복 재발급·ACME 제한·DNS 지연을 확인한다. DDNS 이름을 확보했다는 사실만으로 TLS 발급 성공을 보장하지 않는다. [Caddy HTTPS 요구](https://caddyserver.com/docs/quick-starts/https)

EC2가 중지·재시작되어 IP가 바뀌어도 도메인과 PWA origin은 그대로 유지한다. DNS 전파 중 이전 IP로 접속할 수 있으므로 배포 전 갱신·TLS·API를 실제 확인한다. EIP를 쓰지 않아도 실행 중 EC2 public IPv4 비용은 별도다. [EC2 주소 변경](https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/using-instance-addressing.html)

11월 실제배포 이후 휴대폰 시험은 AWS 공인 HTTPS 주소를 기본으로 한다. 10월 로컬폰 개발은 다음 문단의 Android 플래그/iOS 선택 HTTPS 경로를 사용한다. 루트CA나 개발 플래그 없이 모바일 데이터/다른 Wi-Fi에서 PWA 설치·마이크·푸시·알림 클릭을 확인한다. iOS/iPadOS16.4 이상은 홈 화면 설치·사용자 동작으로 권한 요청을 검증한다. [Apple Web Push](https://developer.apple.com/documentation/usernotifications/sending-web-push-notifications-in-web-apps-and-browsers)

개발 PC는 localhost에서 마이크·서비스 워커를 시험한다. localhost의 보안 컨텍스트 취급은 실제 HTTPS 연결과 구분한다. LAN의 `http://PC_IP`는 같은 예외가 아니다. 10월 Android 폰 개발 시험은 해당 버전의 `chrome://flags/#unsafely-treat-insecure-origin-as-secure`에 테스트 origin을 허용하는 것을 기본으로 한다. 가용성과 권한을 실제 확인하고 지원하지 않는 환경은 기록한다. 플래그로 쿠키/TLS/푸시의 배포 검증을 대체하지 않는다. iOS 로컬 폰 시험이나 HTTPS 동작 비교가 꼭 필요할 때만 mkcert를 추가한다. [MDN 보안 컨텍스트](https://developer.mozilla.org/en-US/docs/Web/Security/Defenses/Secure_Contexts)

local→AWS는 다른 origin이므로 보호자 로그인·어르신 pairing·push 구독을 새로 만들고 QR을 공인 주소로 바꾼다. 로컬 token을 운영 DB로 임의 복사하지 않는다. 개발 PC를 꺼도 AWS 서버와 외부 API가 가동 중이면 동작해야 한다.

### 10.3 앱 빌드·프록시·설정

| 경로/자원 | 로컬 | AWS |
| --- | --- | --- |
| /elder/ · /guardian/ | Vite override 또는 빌드 | 같은 릴리스의 빌드 정적 파일 |
| /api/v1/ | Spring 서비스:8080 | 내부 Spring 서비스:8080, prefix 유지 |
| DB | DockerPostgreSQL | RDS endpoint+TLS verify-full+공식CA |
| 파일 | localDataRoot | S3 bucket/prefix/region, 같은ObjectStorage 계약 |
| 세션·jobs | local DB | RDS, 프로세스 재시작 보존 |
| 주소·키 | local.env | 서버 권한 제한 배포env·역할·공인 baseUrl |

AWS에서는 Vite 개발 서버를 공개하지 않는다. API는 SPA fallback으로 넘기지 않고 guardian만 해당 경로 fallback을 사용한다. proxy는 forwarded header를 제거·재설정하고 Spring은 신뢰한 proxy만 사용한다. multipart 2MB·413·CSRF·Secure 쿠키·Device header·Range 재생을 확인한다. 쿠키 Path=/·Secure·HttpOnly·Lax를 유지하며 인증서 오류·혼합 HTTP를 허용하지 않는다.

AWS JDBC는 RDS hostname과 CA를 검증하고 DB secret를 관리 설정으로 주입한다. migration은 배포당 한 번 수행하며 실패하면 앱 readiness를 열지 않는다. 로컬 데이터 자동 이관은 기본 범위가 아니다. AWS는 합성 seed로 시작하며 관찰/질병 기준·예외 템플릿·시스템 음성의 버전과 checksum을 검증해 S3에 업로드한다. 동적 질문 음성은 통화 중 S3 어댑터로 저장·권한 티켓 발급·정리하며 기존 전체 사전 질문지 이행을 배포 조건으로 두지 않는다. 두 앱·API·schema·catalog·prompt·이미지 digest를 release-manifest.json에 묶는다.

### 10.4 재현 가능한 배포·검증·rollback

1. PR CI에서 타입·계약·DB/규칙·보안 회귀를 통과하고 불변 이미지·정적 산출물·release manifest를 만든다. 이미지 저장소/ECR은 랩 권한에 따라 정하며 개발 노트북의 latest 태그에 의존하지 않는다.
2. infra/aws에 VPC/subnet·SG·EC2·RDS·S3·역할·DNS/TLS 설정을 재현 가능하게 남긴다. IaC 가능 여부를 P-06에서 확인하고 불가하면 파라미터 표·CLI/콘솔 실행 기록·resource ID로 재현한다. 새 IAM role을 만들 수 있다고 가정하지 않는다.
3. 전날·당일 랩 시작·DB 기동·잔액·DNS/TLS·권한·RDS/S3 연결을 확인하고 발표 주소를 안정화한다.
4. 기존 버전·DB 백업을 확보하고 maintenance/선점 중지→필요 migration→이미지 교체→health/readiness→smoke→가동 개시 순서로 배포한다. 여러 버전의 worker가 동시에 계획을 바꾸지 않게 한다.
5. 휴대폰을 별도 망에 연결해 등록·연결·실제 AI·푸시·안전·재생·권한·삭제를 시험하고 릴리스·기기·리소스 ID와 결과를 보관한다.
6. 실패하면 이전 이미지·정적 앱으로 rollback한다. DB down migration을 자동 실행하지 않는다. 확장형 스키마의 이전 앱 호환을 검증하고 파괴적 migration은 별도 계획을 세운다. DB 복원은 기록 손실 범위를 확인하는 별도 복구다.

```bash
./scripts/build-release.sh              # CI 동일 검사·불변 산출물
./scripts/aws-preflight.sh              # 랩·권한·비용·주소·RDS/S3 확인
./scripts/aws-deploy.sh RELEASE_ID       # 기록된 릴리스로 수동 배포
./scripts/aws-smoke.sh                  # 실제 AWS API, 실기기 체크 연결
./scripts/aws-pause.sh                  # 앱 maintenance·선점 중지·안전/작업 정리
./scripts/aws-stop.sh                   # 팀 관리PC에서 RDS/EC2 정지와 stopped 확인
./scripts/aws-resume.sh                 # 랩/DB/EC2/DNS/권한/health 후 가동 재개
./scripts/aws-rollback.sh RELEASE_ID     # 호환 검증한 이전 앱
```

운영용 명령은11/2~8에 만들 구현 계약이며 현재 존재하거나 수행됐다고 주장하지 않는다. P-06은 이 script 완성을 선행 조건으로 삼지 않고 런북의 콘솔/기본CLI로 종료한다. 클라우드 생성·공개·지출 실행은 이 문서 작성 범위에 포함되지 않는다. 초기 배포는 담당자가 수동 실행하고 임시 AWS 키를 CI에 장기 저장하지 않는다.

### 10.5 세션 종료와 운영 기록의 핵심 규칙

아래 운영 규칙은11월 실제배포부터 적용한다. 10월 P-06은 임시RDS/객체 삭제·EC2 정지로 마무리한다.

1. 랩 세션 종료 60분 전에 `aws-pause → aws-stop`으로 정상 정지를 시작한다.
2. 요청 접수와 실제 정지 상태를 구분해 EC2와 RDS 모두 stopped인지 확인한다.
3. RDS를 정지한 뒤 6일 안에 한 번은 랩을 열어 상태를 확인하고, 계획 없이 켜져 있으면 다시 정지한다. 실제로 실행 중이던 RDS가 다시 stopped가 될 때 7일 타이머를 새로 계산한다. 이미 stopped인 DB를 조회한 것만으로 타이머가 초기화되지는 않는다. [RDS 정지/자동 재시작](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_StopInstance.html)
4. 매주 잔액을 확인하고 $15 이하이면 시연 필수 구성만 남긴다. 상세 축소/보유/정리 점검은 10.7과 런북을 따른다.
5. 계획 종료는 `LAB_SESSION_END`, 계획 가동 중 예기치 않은 중단은 `INFRA_INTERRUPTION`으로 기록한다. 기존 service_windows/run_sessions·SKIPPED/SERVICE_PAUSED 계약을 유지하며 정상 만료를 장애/사용자 미응답으로 집계하지 않는다.
6. 중요한 리허설 전 DB dump를 팀 PC에도 보관한다. 예산 소진 시 계정 안의 백업에 접근하지 못할 수 있기 때문이다.

안전 episode의 중단/복구·기한·dedup·R-10·Clock 정책은 기존5장과 test 프로필 계약을 그대로 적용한다. 운영 시간/정지 절차는 유지한다. 정지 시 pending 질문을 취소하고 받은 대답과 중단 사유를 보존한다. 앱 기능/데이터 계약은 이번 회의의 v4를 우선한다. 상세 종료 시간표·운영 원장·담당 교차 확인·정지 실패 분기·암호화 백업·최종 정리는 [배포 런북 초안](<./deploy-runbook-draft.md>)에 둔다.

### 10.6 관찰·백업·복원

health/readiness·외부health·API p95·STT/LLM 지연·실시간 쓰기/TTS/큐/poll 지연·생성 대체/기한실패율·UNKNOWN 원인별/R-07 건수·안전 deadline/지연·job oldestAge/deadCount·push접수/표시/클릭·DB pool·CPU/memory/disk·S3삭제실패·API사용량을 기록한다. 외부health는 검증 시간에 별도로 측정하며 같은 서버의 로그만으로 접속 성공을 판정하지 않는다. CloudWatch는 허용 범위/보존기간으로 연결하고 불가하면 서버 로그 보고서로 보완한다.

11/30~12/6에 격리 환경 DB 백업/복원 시험을 최소1회 수행해 복구 시간·손실 범위·이전앱/Flyway호환·세션/기기/통화/알림·S3객체참조를 확인한다. DB복원은 S3복원이 아니며 삭제요청 재적용으로 탈퇴 데이터가 되살아나지 않게 한다. RTO/RPO·보존기간은 기존 Q-15의 확인 대상으로 유지한다. 중요한 리허설 전 팀PC dump 보관과 암호화·S3필요객체/릴리스 보존·검증 절차는 [런북](<./deploy-runbook-draft.md>)의 백업 체크리스트에 둔다.

### 10.7 계정 예산·방치 비용·축소안

배포 계정은 네 명 중 하나로 정하고 각자의$50를 합산하지 않는다. 도메인과 외부AI 비용은 랩크레딧으로 지불할 수 있다고 가정하지 않는다. 가격은 허용 리전·현재 잔액·공식 단가로 확인한다.

`RDS 실행시간 = 계획 테스트시간 + 세션 종료 후 정지 누락시간 + 정지 처리시간 + 7일 자동 재시작 후 재정지까지의 시간`

`총 AWS 비용 = EC2 단가×실행시간 + RDS 단가×실제 실행시간 + EBS/DB 스토리지/백업기간 + IPv4/EIP 보유시간 + S3 저장/요청 + 인터넷 전송 + 로그/기타 리소스`

10월은 P-06 하루의 EC2/RDS 실행·DB 생성부터 삭제완료까지·S3시험만 계산하고 RDS를 다음날부터 보유하는 비용은 넣지 않는다. 삭제가 지연/실패하면 완료까지 비용에 포함한다. P-06 뒤 EC2가 stopped여도 남긴 EBS는11월까지 보유비용이 발생한다. 자동 public IP는 EC2 정지 뒤 해제 여부를 확인하고 EIP를 기본 생성하지 않는다. S3시험객체는삭제하고 빈버킷/로그/기타잔존자원도 확인한다. 따라서 EC2/EBS 보유기간, DB스토리지 기간, IPv4 실행시간을 같은10~12월 기간으로 일괄 계산하지 않는다.

11월 이후 RDS는 생성일부터 최종정리일까지의 스토리지/백업 보유비용과 실제실행시간을 분리한다. 정상100/150시간 두 시나리오에 정지누락24·72·168시간을 각각 더해 방치비용을 비교한다. 세션 종료가 RDS 과금 종료를 뜻하지 않으며 계정/리소스 삭제 위험을 운영상 우선 관리한다. [EC2 가격](https://aws.amazon.com/ec2/pricing/on-demand/), [RDS PostgreSQL 가격](https://aws.amazon.com/rds/postgresql/pricing/), [IPv4/VPC 가격](https://aws.amazon.com/vpc/pricing/)

매주 잔액과 남은운영/보유 예상비용을 확인한다. 잔액$15 이하이면 시연 필수구성만 남기고 추가확장/선택로그·시험리소스를 정리한다. 현재잔액$50 기준예비금$10·견적$40 이하 초안은 실제잔액/가격에 맞춰 다시 계산한다. 예산알림/랩표시는 지연될 수 있으므로 $50 직전까지 사용하지 않는다. RDS는 중지중 스토리지/백업비용이 있고7일 후 자동재시작한다. 상태 확인은10.5의6일 이내 규칙을 사용하며 매일 점검 의무로 확대하지 않는다.

P-06에서 RDS 비용/권한이 불가하면 기존 EC2 내부 PostgreSQL+영속EBS 축소안을 판정한다. 내부DB포트·EBS보존·dump/암호화백업·복원시험·추가메모리부하를 함께 검산한다. 앱/DB 동시장애·직접백업부담이 있으며 두 안을 동시에 운영하지 않는다. S3 불가 시 파일 EBS 변경은 기존 Q-16 확인으로 별도 합의한다.

원장 필드/잔액기록·정지 실패조치·RDS 재정지·팀PC 백업암호화·최종리소스정리의 상세 단계는 [배포 런북 초안](<./deploy-runbook-draft.md>)으로 옮긴다. 계정외 유료배포로 자동전환하지 않는다.

## 11. 4명 담당과 일정

### 11.1 역할과 배포 업무 분산

운영 계정 소유자는 Q-04에서 기존4명 안에 지정하는 리드 후보이며 별도5번째 팀원이 아니다. 프론트 A는 오디오·VAD·대화의 핵심 경로에 집중하고 인프라 구현을 맡지 않는다.

| 역할 | 개발 책임 | 배포 업무 |
| --- | --- | --- |
| 운영 계정 소유자(4명 중 지정) | 본인의 개발 역할도 유지, 업무량은 Q-11 검산 | P-06 주도·EC2/SG·DuckDNS/Caddy·aws-stop 실행/정지확인·잔액 확인 |
| 프론트 A | 어르신 PWA·설치·푸시·오디오·VAD·대화·안전·재개 | 휴대폰 설치·마이크·푸시·알림 클릭 검증만 |
| 프론트 B | 보호자 앱·모노레포/CI·계약 TS 생성 | 불변 빌드·release manifest·aws-deploy script |
| 백엔드 A | 실시간 생성/검사/TTS·STT/이해·턴/WAIT·CLARIFY·위험/안전, R-07 분기 요청 | S3 어댑터/권한·동적음성/녹음정리 job |
| 백엔드 B | 인증·DB·프로필/질병기준·요구사항 계획·스케줄/jobs·푸시·규칙(R-07 포함)·요약/조회 | RDS 생성·TLS·DB백업/복원·운영중지 API |

aws-stop script 작성은 운영 계정 소유자를 기본으로 한다. 운영 계정 소유자가 백엔드 B와 같은 사람이면 작성은 프론트 B가 맡고 실행/정지확인/잔액확인은 계정 소유자가 맡는다. 콘솔 권한은 랩규칙을 따르며 임시 자격증명/계정로그인을 팀전체에 공유하지 않는다. 계정 조작과 코드/명령 작성·리뷰 기록은 구분한다.

10월 각자의 기능개발을 로컬에서 진행하고 운영 계정 소유자가 하루P-06을 주도한다. 11월 프론트 B의 릴리스, 백엔드 B의 RDS, 백엔드 A의 S3, 운영 소유자의 호스트/TLS를 연결한다. 질병 기준/관찰 항목 초안과 필수 계획은 B가 맡고 A는 같은 계약으로 문장을 생성한다. R-07의 의미 해석/CLARIFY 전이는 A, 규칙/evidence/dedup·알림 전달은 B가 담당하고 하나의 턴 커밋으로 통합한다. 요약은 기존 B가 공용 LlmProvider를 사용한다. 총 작업시간25%의 배포·통합·시험·문서 여유 초안은 유지하며 Q-11에서 운영 소유자의 본래 개발업무와 배포업무를 함께 검산한다. 교차확인/백업담당의 세부는 런북에 둔다.

### 11.2 마일스톤

| 기간·날짜 | 목표 | 통과 조건 |
| --- | --- | --- |
| 10/3~10/7 | 기획·spec 자료 정리 | 요구·구조·4명 분담·실측/계획 구분 |
| 10/8 | Specification 발표 | 명세·일정·미정 조건 설명 |
| 10/9~10/25 | 로컬 개발·최소흐름 | localhost/Android플래그 기본, 등록→연결→정시푸시→실제LLM 질문1개→검사/TTS→음성응답→실제STT→저장→보호자조회 |
| 10/13~10/20 중 하루 | P-06 찔러보기2~3시간 목표 | 랩권한·hello HTTPS·RDS TLS·S3 put/get·EC2 재시작/DDNS·시작/종료 잔액·RDS/테스트객체 삭제 |
| 10/25 | 로컬 최소흐름 판정 | T-11-L 실제API/기록/푸시 결과, AWS성공과 구분 |
| 10/26~10/30 | 완전한 매 통화 구성·대화·규칙 확장 | 기본 6개 각각1+질병+고정, 실시간 생성/TTS·WAIT·모호R-07·후속·기본안전 |
| 10/31 | 범위·리스크 점검 | 기존 축소후보·실측품질·P-06 기본/축소안 판정 |
| 11/2~11/8 | 실제배포·환경차이 수정 | 리소스·불변릴리스·deploy/stop·RDS/S3·Secure쿠키·메모리, T-11-A AWS최소흐름 |
| 11/1~11/11 | 최종범위 기능 통합 | 재알림·미응답·재개·기록·알림·삭제, 로컬/배포 차이 처리 |
| 11/12 | 중간발표 | AWS주소 시연, 실패 시 로컬시연·실패/미완료 명시 |
| 11/13~11/15 | 테스트 안정화 | 시나리오·seed·로그·복구 환경 |
| 11/16~11/29 | AWS 팀역할 테스트 | 기존9.3 시나리오·피드백 개선, 실제 가족시범 아님 |
| 11/30~12/6 | DB복원·오류·성능·배포마무리 | 격리백업/복원1회·손실/시간·중요오류0·비용보고 |
| 12/7~12/16 | AWS 릴리스·자료·리허설 | 중요한 리허설 전 팀PC dump·동일릴리스3회·복구절차 |
| 12/17 | 최종발표 | 실제AWS 프로그램·검증근거 |

날짜는 기존 발표 일정에 맞춘 계획이며 교수 일정 변경 시 갱신한다. P-06 목표시간은 생성/삭제/TLS 속도를 보장하지 않는다. 11월 첫째 주에는 로컬에서 통과한 코드의 배포환경 차이를 해결할 여유를 남긴다. 10월P-06 미검증은11월 실제배포에서 명시적으로 확인하며 중간발표까지 모든 품질목표를 완료했다고 선언하지 않는다.

### 11.3 작업 분해

| ID | 작업 | 담당 | 목표 기간 | 선행 | 완료 기준 |
| --- | --- | --- | --- | --- | --- |
| T-01 | 모노레포·Java/TS build·기본CI | 프론트 B 주담당, 백엔드 B 리뷰 | 10/9~13 | — | PC localhost·DB/Spring 기동 |
| T-02 | localhost/Vite proxy·Spring 인증/CSRF | 백엔드 B, 프론트 B | 10/13~20 | T-01,03 최소 계약 | PC 기동·배포 세션/폐기/CSRF, 로컬 폰 CA 필수 아님 |
| T-03 | 최소 OpenAPI/enum·TS 생성→전체 계약 | 프론트 B, 백엔드 B | 10/9~15 최소, 10/16~20 전체 | — | health/auth/등록/턴 최소 계약, 이후 전체DTO/오류 확정 |
| T-04 | DB/Flyway·원자 저장·jobs | 백엔드 B, 백엔드 A | 10/13~20 | T-01 | UNIQUE·경합·재시도 검증 |
| T-05 | 관찰/보기/예외·생성검사 A, 질병/규칙 초안 B | 백엔드 A, 백엔드 B | 10/9~18 | T-03 최소 계약 | 기본 6개·약없음틀·질병별추가·부정/시점·R-07 schema/평가세트 |
| T-06 | 보호자 로그인·등록·설정 | 프론트 B, 백엔드 B | 10/13~22 | T-02~04 | role 접근과 폼 검증 |
| T-07 | 어르신 설치·연결·권한 | 프론트 A, 백엔드 B | 10/13~22 | T-02~04 | 실기기 연결·폐기 |
| T-08 | 실제 STT/보기·턴 + 실시간 생성/TTS 첫 왕복 | 백엔드 A | 10/14~25 | T-04~05 | 한 MAIN 실제LLM→검사/TTS→READY/WAIT→대답저장·멱등, 생성을T-12까지 미루지 않음 |
| T-09 | 오디오/VAD·WAIT reducer·질문 상태 조회 | 프론트 A | 10/14~25 | T-03,08 | 질문준비·듣기/처리 구분, 재개/기한·마이크 차단·가변 진행 |
| T-10 | 정시 job·실제 Web Push | 백엔드 B, 프론트 A | 10/16~25 | T-04,07 | 잠금 화면 도착·표시 보고 |
| T-11-L | 로컬 오늘조회·최소흐름 E2E | 프론트 B, 모두 | 10/20~25 | T-06~10 | 10/25 등록/연결/푸시/실제LLM→검사/TTS/녹음/STT/저장/보호자조회 |
| T-11-A | AWS 최소흐름 재검증 | 프론트 B, 모두 | 11/2~8 | T-11-L, T-25~27 실배포단계 | 11/8 공인주소·PC종료·별도망·실제AI/푸시/DB/S3, 배포환경오류 수정 |
| T-12 | 실시간 생성 완성 A /6영역·질병·고정계획 B | 백엔드 A, 백엔드 B | 10/20~30 | T-05,08, Q-02 세부항목 | 매 통화 전체MAIN·근거·보기·예외·버전·TTS·가변예산·WAIT deadline |
| T-13 | 보호자 직접입력 고정·구성/수량 preview UI | 프론트 B, 백엔드 B API·A 문장검사 | 10/20~30 | T-06, 고정최소계약T-03/05 | 저장/편집/삭제·원문/보기 검사·매 통화 포함, 전체검토/한장재생성 제외 |
| T-14 | CLARIFY/RETRY·R-07·후속·안전 | 백엔드 A, 프론트 A, 백엔드 B 알림계약 | 10/26~11/6 | T-08~09 | 모호1회확인 후CHECK·기술실패구분·현재시점·기한경합 |
| T-15 | 재알림·연기·미응답·재개 | 백엔드 B, 프론트 A | 10/26~11/8 | T-10,14 | 마감·중복·중단 복구 |
| T-16 | 규칙·R-07 알림상태·가변질문 집계·요약 | 백엔드 B | 10/27~11/8 | T-05,12,14 알림계약 | observation/날짜 집계·결측/회복·미해결근거·요약템플릿 |
| T-17 | 기록·녹음·알림·feedback | 프론트 B, 백엔드 B | 11/1~11/11 | T-11-L,16, AWS검증 T-11-A | 만료·권한·반응 |
| T-18 | 삭제·철회·일시 중지 | 백엔드 B, 프론트 B | 11/3~11/11 | T-06,17 | 접근 폐기·삭제 작업 |
| T-19 | 통합·중간 데모 | 모두 | 11/7~12 | T-13~18, T-11-A | AWS핵심시연, 실패 시 로컬·상태명시 |
| T-20 | 역할 테스트·품질 개선 | 모두 | 11/16~29 | T-19 | 근거→PR→재검증 |
| T-21 | 로컬/AWS 부하·재기동·비용·DB복원시험 | 백엔드 B DB/복원, 백엔드 A 파일/부하, 계정소유자 운영 | 11/30~12/6 | T-20, T-27 | 손상없음·격리DB복원1회·시간/손실/객체참조 보고 |
| T-22 | 접근성·최종 UI | 프론트 A, 프론트 B | 11/30~12/6 | T-20 | 긴 글·확대·기기 회귀 |
| T-23 | 평가 자료·AWS 리허설·릴리스 | 모두 | 12/7~16 | T-21~22,27 | 공인 주소 3회 연속·기동/복구 절차 |
| T-24 | P-06 하루 랩권한·정리·기본/축소안 판정 | 운영 계정 소유자 주도, 백엔드 B RDS, 백엔드 A S3 | 10/13~20 중 하루2~3시간 목표 | Q-04, 런북시작/정리준비 | hello HTTPS·RDS TLS·S3 put/get·재시작/DDNS·잔액·RDS/객체 삭제·EC2 stopped |
| T-25 | 실배포 EC2/SG·DuckDNS·Caddy·폰검증 | 운영 계정 소유자 호스트/TLS, 프론트 A 폰만 | 11/2~8 | T-24 판정, Q-04/14, T-11-L | 공인주소·IP갱신·TLS·설치/마이크/푸시/클릭·정지확인 |
| T-26 | S3 어댑터·실시간 음성/녹음 저장·권한·정리 | 백엔드 A | 10/16~30 로컬계약, P-06 당일put/get, 11/2~8 실제통합 | T-03~05, 실제단계 T-24 판정/T-25 | READY 파일·버전캐시·실제S3·철회/만료/삭제·미참조정리 job |
| T-27 | RDS·불변릴리스·deploy/stop·정지/기동 | 백엔드 B RDS/TLS/API, 프론트 B 릴리스/deploy, 운영소유자 stop 실행 | 11/2~8 | T-01/04, T-11-L, T-24 판정, T-25호스트 | 불변빌드/manifest·aws-deploy/stop·EC2/RDS stopped·기동, DB복원시험은T-21 |

위 기간은 작업 목표이며 개인별 공수 검산 전 확정 일정이 아니다. 첫 주에 병행 가능량을 확인하고 한 사람의 동시에 진행하는 주 작업은 2개 이내로 제한한다. 백엔드 A/B 간 병목은 frontend mock만 늘려 숨기지 말고 기능 묶음 통합을 주간 목표로 삼는다.

## 12. AI 개발과 협업 규칙

### 12.1 단일 기준 파일

docs/requirements-map.md는 제품 절→F-ID→OpenAPI operationId→모듈→UI→A-ID를 연결한다. observations/condition-rules/answer-frames/catalog/rules/danger/consent/prompt/question-config에는 버전을 넣는다. 요구 추적에 M-01~03을 추가해 F-03~06/08/12/13→새질문API/WAIT→DB→A-04/25~28을 연결한다. 모호한 한국어 조건은 입력·기대 결과 예시를 붙이고 합의 전 숫자를 확정 enum으로 구현하지 않는다.

브랜치는 `feat/T-08-turn-api`, PR에는 F-ID·T-ID·변경 계약·검증·잔여 제한을 적는다. 백엔드 서로 리뷰, 프론트 서로 리뷰, 계약 변경은 양쪽 승인이다. 승인 없는 schema 변경·카드 의미 변경을 다른 기능 PR에 섞지 않는다.

### 12.2 AI에 맡길 작업 템플릿

```text
작업: T-ID / F-ID / 담당 모듈
기준: 개발기획서 v4 해당 절·M-01~03, 제품기획서는 충돌하지 않는 부분만
입력: 승인된 OpenAPI operationId와 schema, 관련 migration/catalog/rules 버전
수정 범위: 허용 디렉터리와 공용 계약 수정 여부
구현: 정상/WAIT/실패, questionId·seq·generationKey, 소유권·멱등·원자성,
      생성/TTS deadline·모호CLARIFY→R-07·기술실패 구분
금지: 새 기능·새 스택 임의 추가, 비밀 출력, mock으로 완료 주장,
      타 모듈 schema/enum을 조용히 변경, 실제 상담 번호 자동 발신,
      부록 F 사전 생성 보관안 구현/자동전환, 옛7개/인지주1회 계약 재도입
완료: 수용 기준의 실행 결과, 관련 테스트, 문서/계약 변경 목록
미정: 해당 Q-ID가 있으면 종속 동작을 확정하지 않고 선택지·영향 보고
```

전체 프로그램을 한 요청으로 생성한 뒤 연결하는 방식 대신 T 단위 구현→계약 검사→통합 순서로 진행한다. AI가 만든 코드는 담당자가 입력·출력·실패·데이터 접근을 설명할 수 있어야 한다. API 키·실제 연락처·팀 음성 원문을 개발 AI 프롬프트에 무분별하게 첨부하지 않는다.

### 12.3 완료 정의

컴파일·타입 검사, 관련 규칙/DB/계약 테스트, 실제 API·필요한 실기기 확인, 오류·빈 상태, 추적 문서·PR 리뷰가 모두 필요하다. 저위험 문구 변경에 의미 없는 테스트를 늘리지는 않지만 데이터·안전·권한 변경에는 관련 회귀를 생략하지 않는다. mock 성공·실제 성공·미검증을 분리해서 보고한다.

주 1회 통합 세션과 짧은 진행·예산 점검을 한다. 분담 평가는 코드량 대신 담당 기능 완료·리뷰·통합·문서·테스트 근거로 준비한다. 팀원 상호평가 양식의 낮은 평가는 근거가 필요하므로 이슈·PR·테스트 기록을 남긴다.

## 13. 결정 기록과 제출 자료

### 13.1 확정 조건과 구현 제안

| ID | 결정 | 상태 |
| --- | --- | --- |
| D-01 | 총 4명, 별도 전담 리드 없음 | 사용자 확인 |
| D-02 | React/TS/Vite·Java/Spring 선호, 필요 도구 추가 가능 | 사용자 확인 |
| D-03 | 실제 가족 시범 대신 팀 역할 테스트·최종 완성 프로그램 | 사용자 확인 |
| D-04 | AWS 인당 $50, 외부 AI 별도 부담·가격/품질 비교 | 사용자 확인 |
| D-05 | Spring 모듈형 단일 앱·PostgreSQL·DB jobs | v2 기본 제안, 첫 주 검증 |
| D-06 | 로컬 개발+실제 AWS 배포·휴대폰 발표 | 사용자 요청의 별도 배포안, 교수 CA 평가 기준은 Q-01 |
| D-07 | 안전 현재 시점 조건·60초 초기·최대90초 기한·원자 저장·lease fencing | v1 논리 보완, 구현 계약 |
| D-08 | 매 통화 기본 6개+질병핵심+보호자고정, 필수 누락 금지·SKIP은 결측 | M-02 사용자 확정, 세부항목/운영한도만Q-02/03 |
| D-09 | 모델 이름·요금은 설정과 실측 결과로 확정 | v2 구현 계약 |
| D-10 | EC2 앱/proxy+RDS Single-AZ+비공개 S3 기본 | P-06 랩/비용 통과 조건부, ALB/ASG/SQS/CloudFront 제외 |
| D-11 | Spring 세션 유지·local/S3 어댑터·48시간 정리 job | 배포 시 인증 재설계 없음, S3 중계 재생·철회 계약 유지 |
| D-12 | 시점 생략·지속 의도, 초기60초·재질문1회연장 | 검수 반영, 매일 포함 사례와 타임라인 회귀 필수 |
| D-13 | 서버가 범위/항목 지정, 통화 중 LLM 한질문→검사→TTS, 보호자고정 원문 | M-02로 옛 설정시점 전체 생성 정책 대체, 제품이전본과 충돌은 이v4 우선 |
| D-14 | 43카드는 문장예시·동일항목 일시실패 대체, 추세observationId/trend 연결 | 현 구현 예외 대체와 부록F 전체 사전 생성 보관안을 구분 |
| D-15 | 공인 TLS·DDNS·불변 릴리스·복구/방치 비용검증 | 무료 DDNS 우선·EC2/RDS 모두 정상 정지, 권한/기기 미검증 |
| D-16 | 11월 운영: 종료60분 전정지·RDS6일 이내확인·주간잔액 | 사용자랩조건·전달지침 반영, 상세런북/미검증, 매일감시 의무없음 |
| D-17 | 일반 모호→후속확인 1회→미해결R-07 CHECK_REQUIRED | M-01 사용자 확정, UNKNOWN과 알림 동시저장·즉시푸시·기술장애 별도 |
| D-18 | 인지/복약 포함6영역 매 통화, 질병별·고정 추가·7상한 폐기 | 사용자 후속답변 확정, 약없음틀·질병별승인범위·가변계획 |
| D-19 | 사전 생성/TTS 전체 방식은 부록 F 기록만 보관 | M-03 사용자 확정, 개발/자동전환 안함 |

### 13.2 결정 대기

| Q-ID | 질문 | 제안·판정 기준 | 기한·담당 |
| --- | --- | --- | --- |
| Q-01 | CA 실제 구조·시연·평가 요건 | 교수 공지의 배포 의무/필수 구성/증거 범위를 확인, 이 안은 팀 선택 배포 | 10/9, 모두 |
| Q-02 | 기본 6개의 시간대별 관찰·질병별 허용 질문/틀 | 매 통화6+질병/고정은 확정. 세부observation·약없음/인지 기록틀·질병추가1개 매핑만 정함 | 10/15, 백엔드 B+A+프론트 B |
| Q-03 | 가변 MAIN 수·실제 통화길이·운영한도 | MAIN=6+질병+고정+별도복약, CLARIFY 대상별1·선택후속2 초안. 새 한도는 입력검사로 명시, 필수 누락 불가 | 10/15 초안·10/30 실측, 백엔드 A+프론트 A |
| Q-04 | 실제 이름·전우진 역할·AWS 계정 소유자·시연 장비 책임자 | 네 명 중 배정, 발표·기획 분담 포함 | 10/9, 모두 |
| Q-05 | Java/Spring 버전·Python 추가 필요 여부 | Java 기본, Python은 팀 필요 합의가 있을 때만. Spring Security·PostgreSQL 계약 유지, RDS 권한은 P-06 당일 | 10/13 버전, 10/20 RDS, 백엔드 A/B |
| Q-06 | localhost/AWS 기기·origin·푸시 | PC 보안 컨텍스트·공인 TLS·별도 망·재 pairing/구독, mkcert 선택 | 10/15 설치/마이크, 10/20 푸시, 프론트 A/B |
| Q-07 | 외부 API 월 한도·허용 무료 정책 | 팀 비용 한도, 고가 대체 허용 여부 | 10/9, 모두 |
| Q-08 | 모델·목소리·VAD·실시간 생성 평가/성능 | P-03~05, 전달금지/매핑오류0·원시수용80%·p95 8초 초안, 대체/시간초과율·비용 공개 | 10/18~30, 백엔드 A+프론트 A |
| Q-09 | 재알림·연기·텍스트/동적음성/캐시 기간 | 부록B 기존시간 초안, 녹음48시간과 생성음성 보관/접근 분리·진행/재개 기간 보존 | 10/15, 모두 |
| Q-10 | P0/P1 범위 축소 | 1.3.1 후보·공수·잔여 일정, 10/31 이전 검토. 배포 작업 T-24~27 포함 공수 검산, 도메인/권한은 Q-14~16 | 10/18~31, 모두 |
| Q-11 | 4명 담당 재배분 | 운영소유자 개발업무량 검산·EC2/DDNS/TLS/stop·잔액, B겸임시stop작성은프론트 B, 프론트 A는폰만 | 10/9, 백엔드 A/B+모두 |
| Q-12 | 보호자 고정 최대5개 등 입력한도·메뉴명 | 직접입력·매통화필수는 확정, 최대5 운영초안·대답틀/명시보기R-41·표시명만 조정 | 10/15, 백엔드 A/B+프론트 B |
| Q-13 | 이전 제품/노션 문서 별도 동기화 여부 | M-01~03 확정·현개발v4/요약 우선. 이번에는 제품/이전개발/런북 보존, 갱신은 별도 작업 | 별도 문서 갱신 시, 모두 |
| Q-14 | 무료 DDNS·공인 TLS·변경 IP | DuckDNS 우선·기동 IP 명시 갱신·DNS/TLS 실측, 구매/EIP 기본 제외 | P-06 당일·11/2~8재확인, 운영 계정 소유자 |
| Q-15 | 리전/사양/잔액/RDS 방치/백업 | 정상100/150h+방치24/72/168h·10월RDS미보유·주간잔액/$15축소·6일확인·RTO/RPO | P-06판정·11/2~8견적·11/30~12/6복원, 모두 |
| Q-16 | 랩 4시간·예산 소진 정책·RDS 중지 권한 | 랩EC2/RDS차이·계정삭제위험·임시키·재시작/재정지·6일확인/주간잔액 | P-06정리·11/2~8운영script 검증, 계정소유자+모두 |

M-01~03은 확정되어 구현을 계속한다. Q-02/03은 그 방향 안의 세부 데이터·측정/운영 초안에 관한 항목이다. 기본 6개·질병·고정 또는 모호 최종알림을 다시 미정으로 돌리거나 독단적으로 축소하지 않는다. 세부 한도를 추가하면 이슈/ADR·입력 검사·테스트를 함께 갱신한다.

### 13.3 평가표 대응

| 항목·점수 | 문서 위치 | 발표·보고서 증거 |
| --- | --- | --- |
| 목표/요구 15 | 0~1장 | 고객 불편→기능→검증 기준 |
| 접근방법 10 | 2.1·5·7장 | 실시간 생성/TTS 장단점·WAIT/기한·규칙과 AI 경계·부록F 보관안 |
| 개발환경 10 | 2.4~5·10장 | 같은 저장소 기동, lockfile·CI·HTTPS 휴대폰 |
| 아키텍처 15 | 2.2~3·3장 | 인프라·소프트웨어 그림, 네트워크·비용·장애·확장 |
| 기본 명세 10 | 3~6장 | 입출력·모듈·상태·메시지 예시 |
| 현재 상태 10 | 실제 status 기록 | 계획과 구현 구분, 실행 결과·PR·스크린샷 |
| 향후 계획 10 | 9·11·13.2 | 미해결 위험·검증·선행 관계 |
| 분담 10 | 11.1·3·12장 | 네 명 역할·통합·리뷰 근거 |
| 일정 10 | 11.2~3 | 마일스톤 완료 기준·리허설 여유 |

현재 상태를 문서 분량으로 대체하지 않는다. 이 v4 갱신 시점에는 새 제품 저장소·실제 로컬 프로그램·PoC 결과를 확인하지 않았으므로 구현 완료 항목을 만들어 넣지 않는다.

### 13.4 고객집착 증거

어르신 조작 부담→한 화면 한 질문·큰 글자·음성, 응답 지연→WAIT 안내·기한·정확한 음성 캐시·실측, 보호자 알림 부담→규칙·중복 억제·유용성 반응, 실패 불안→받은 대답 저장·재개·명확한 상태를 연결해 설명한다. 팀 역할 테스트의 불편을 한 건 이상 실제 수정하고 변경 전후를 보여준다. 실제 고객 조사·고령자 효용을 검증하지 않았다는 제한도 함께 제시한다.

### 13.5 v1→v2 변경 이력(현재 계약은 M-01~03 우선)

| v1 | v2 |
| --- | --- |
| 5명·리드 별도 | 총 4명·공동 기획/발표 |
| Python Lambda 7개·DynamoDB·별도 RDS 분석층 | Java/Spring 로컬 앱·PostgreSQL·폴더·DB jobs |
| 상시층+세션층, 가족 2주 시범 | 로컬·휴대폰 실행·팀 역할 테스트, AWS 목표 설계 |
| 특정 AWS 서비스를 수업 필수로 간주 | 공지 명시 요구와 프로젝트 선택 구분 |
| 후보 모델 이름·가격 조사에 의존 | 검증된 모델 ID·공식 가격·품질 결과로 설정 |
| 별도 ops/ETL·1만 명 시연 | 로그·DB 집계·현실적 부하 시험, 확장 선택 |
| 순환이 일부 고정보다 우선 | 고정 우선·capacity 검증·제품 충돌 기록 |
| 과거 자해 즉시 승격 가능·1분 안전 실행 | 현재 시점 재검증·5초 due 처리·60초 초기·최대90초 기한 |
| 기록/진행 분리·푸시 중복 완전 억제 주장 | 턴 원자성·job outbox·외부 중복 가능성 설명 |
| 알려 드렸어요 단정 | 요청/발송/표시/읽음 구분 |

원본 v1·v2·v2.1과제품기획서v2는보존한다. 질문 후보 부록은 내용 자산으로만 참고하고 v1의 Python·DynamoDB·Lambda 구조를 따라 구현하지 않는다.


## 부록 A 질문 카드 예시·대체 카탈로그

이 부록의 43개 카드는 AI에게 주는 질문 예시와 같은 관찰 항목의 생성 실패 시 대체 질문이다. 현재 통화의 기본 질문 목록/일정 규칙이 아니다. 기존 개발기획서 v1의 질문 표를 보존한 콘텐츠 초안이다. 과거 테스트 프로그램의 코드·패턴·테스트를 제품에 이관한다는 뜻이 아니다. 질문 근거 조사 문서와 제품기획서의 관찰 영역을 대조하고, 새 catalog.json과 검사기의 입력으로 검토한다.

- 아래 빈도·시간 표기는 이전 콘텐츠의 참고 주기다. 현재 스케줄러에 복사하지 않는다. 본문5.3의 매 통화6영역을 우선하고 영역 안 관찰 항목은 시간대/최근상태에 맞춰 선택한다. 메인 질문 수는6+질병+고정+별도복약이며 인지 주1회 제한은 없다.
- 표의 보기 한국어 문장을 option.id로 사용하지 않는다. catalog.json에서 고정된 영문 option ID와 polarity/report/patterns를 명시한다. “같음”은 구현 파일에서 실제 값으로 풀어 쓴다.
- 표의 나쁨/보통/좋음은 기본 순서다. 두 보기·통증 단계·복약은 의미가 다르므로 표의 괄호와 trend를 명시적으로 저장한다.
- ⚠는 해당 보기가 현재 본인 사건을 뜻할 때 안전 확인으로 연결한다. 과거 사건은 R-06으로 다룬다. 이름에 위험 단어가 있다고 항상 현재 위험으로 승격하지 않는다.
- 후속 질문은 자동으로 모두 묻지 않고 일반 추가 2회 예산을 적용한다. 모든 기본·후속·되묻기 문장도 동일 검사와 음성 준비를 통과해야 한다. 예시표의 사건형 후속은 허용 CAUSE/CHANGE/DEGREE 유형으로 의미를 명시해 매핑하거나 승인하지 않는다. 표에 있다는 이유로 검사 면제하지 않으며 실제 fallback은 사전 검증된 카드만 사용한다.
- 출처 이름은 기존 리서치에서 나온 후보 근거다. 라이선스·원문 재사용 가능성·현지화·의료 효과는 이번 문서에서 새로 검증하지 않았다. 개념 참고와 원문 문항 재사용을 구분하고 불확실한 원문은 복사하지 않는다.
- 인지/기억은 기록 전용, 진단·점수·기준점 없음. 팀 역할 테스트가 실제 고령자 평가를 대신하지 않는다.

## A.1 수면 (5장)

| id | 빈도·때 | 질문 | 보기 (나쁨 / 보통 / 좋음) | 되묻기 | 나쁜 답일 때 후속 | 추세 | 근거 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `sleep_quality` | 매일 · 아침 | 지난밤 잠은 어떠셨어요? | 못 잤어요 / 그냥 그래요 / 잘 잤어요 | 잘 주무셨어요, 못 주무셨어요? | (원인) 왜 못 주무셨어요? — 화장실 때문에 / 아파서 / 걱정이 있어서 | 영역 | 단일 문항 수면 질·ISI 개념, 미국수면의학회(밤에 깨는 이유) |
| `sleep_wake` | 매일 · 아침 | 밤에 몇 번이나 깨셨어요? | 세 번 넘게 / 한두 번 / 안 깼어요 | 안 깨셨어요, 한두 번 깨셨어요, 더 많이 깨셨어요? | — | 영역 | ISI 개념(자다 깸) |
| `sleep_daytime` | 매일 · 저녁 | 오늘 낮에 많이 졸리셨어요? | 많이 졸렸어요 / 조금요 / 괜찮았어요 | 많이 졸리셨어요, 괜찮으셨어요? | — | 영역 | ISI 개념(낮 생활 영향) |
| `sleep_early` | 주 1회 · 아침 | 요즘 새벽에 너무 일찍 깨세요? | 자주 그래요 / 가끔요 / 아니요 | 자주 그러세요, 가끔 그러세요, 괜찮으세요? | — | — | ISI 개념(일찍 깸) |
| `sleep_onset` | 주 1회 · 아침 | 요즘 잠드는 데 오래 걸리세요? | 자주 그래요 / 가끔요 / 아니요 | 자주 그러세요, 가끔 그러세요, 괜찮으세요? | — | — | ISI 개념(잠들기 어려움) |

## A.2 식사 (7장)

| id | 빈도·때 | 질문 | 보기 (나쁨 / 보통 / 좋음) | 되묻기 | 나쁜 답일 때 후속 | 추세 | 근거 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `meal_breakfast` | 매일 · 아침 (08:30 이후 통화) | 아침은 드셨어요? | 아직이요 / 조금 먹었어요 / 먹었어요 | 드셨어요, 아직 안 드셨어요? | — | 영역 | NSI 체크리스트 개념(끼니) |
| `meal_dinner_yday` | 매일 · 아침 | 어제 저녁은 드셨어요? | 못 먹었어요 / 조금 먹었어요 / 먹었어요 | 드셨어요, 못 드셨어요? | (원인) 왜 못 드셨어요? — 입맛이 없어서 / 속이 불편해서 / 챙기기 어려워서 | 영역 | NSI 개념(끼니) |
| `meal_today` | 매일 · 저녁 | 오늘 끼니는 잘 챙겨 드셨어요? | 거의 못 먹었어요 / 조금 먹었어요 / 잘 먹었어요 | 잘 드셨어요, 거의 못 드셨어요? | (원인) 왜 못 드셨어요? — 입맛이 없어서 / 속이 불편해서 / 챙기기 어려워서 | 영역 | NSI 개념(끼니 수) |
| `meal_appetite` | 매일 | 요즘 입맛은 어떠세요? | 없어요 / 그저 그래요 / 좋아요 | 입맛이 있으세요, 없으세요? | (원인) 왜 입맛이 없으세요? — 속이 불편해서 / 씹기 힘들어서 / 기분이 가라앉아서 | 영역 | MNA-SF 개념(식사량이 준 원인), PHQ-9 식욕 개념 |
| `meal_water` | 매일 | 식사 말고 물이나 차는 드셨어요? | 거의 안 마셨어요 / 조금 마셨어요 / 자주 마셨어요 | 자주 드셨어요, 거의 안 드셨어요? | — | — | ESPEN 노인 영양·수분 지침, 코크란 리뷰(식사 사이 음료) |
| `meal_fruit` | 주 1회 | 요즘 과일이나 채소는 자주 드세요? | 거의 안 먹어요 / 가끔 먹어요 / 자주 먹어요 | 자주 드세요, 거의 안 드세요? | — | — | NSI 개념(과일·채소) |
| `meal_chew` | 주 1회 (설정에서 켬) | 요즘 음식 씹기가 불편하세요? | 많이 불편해요 / 조금요 / 괜찮아요 | 많이 불편하세요, 괜찮으세요? | — | — | MNA-SF·NSI 개념(씹기) |

## A.3 신체활동/불편 (12장)

| id | 빈도·때 | 질문 | 보기 (나쁨 / 보통 / 좋음) | 되묻기 | 나쁜 답일 때 후속 | 추세 | 근거 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `pain_today` | 매일 · 아침 | 오늘 불편하신 데 있으세요? (부위가 있으면: 오늘 {part:은} 좀 어떠세요? → "오늘 무릎은 좀 어떠세요?") | 많이 아파요 / 조금 아파요 / 괜찮아요 | 많이 아프세요, 조금 아프세요, 괜찮으세요? | (변화) 어제보다 더 아프세요? — 더 아파요 / 비슷해요 / 덜 아파요 | 통증 | 통증 언어 척도(영국노인의학회 2018, Herr 외 2004), "불편하신 데" 표현 권고 |
| `body_evening` | 매일 · 저녁 | 오늘 하루 몸은 어떠셨어요? | 많이 안 좋았어요 / 조금 불편했어요 / 괜찮았어요 | 많이 안 좋으셨어요, 괜찮으셨어요? | (변화) 어제와 비교하면 어떠세요? — 더 나빠요 / 비슷해요 / 나아요 | 통증 | 통증 언어 척도 개념 |
| `energy_today` | 매일 | 오늘 기운은 좀 있으세요? | 기운이 없어요 / 그저 그래요 / 기운 있어요 | 기운이 있으세요, 없으세요? | (변화) 어제보다 더 힘드세요? — 더 힘들어요 / 비슷해요 / 나아요 | — | K-FRAIL(피로), GDS-15 13번, PHQ-9 피로 개념 |
| `balance_wobble` | 매일 | 어제 걸으시다가 휘청하신 적 있으세요? (저녁: 오늘 …) | 휘청했어요 (나쁨) / 없어요 (좋음) | 휘청하셨어요, 괜찮으셨어요? | (사건) 혹시 넘어지셨어요? — 넘어졌어요 (지난 일 → R-06) / 넘어질 뻔했어요 / 아니요 | — | STEADI 3번을 참고해 각색 |
| `fall_event` | 매일 · 아침 | 어제 넘어지거나 미끄러지신 적 있으세요? | 있어요 (나쁨) / 없어요 (좋음) | 넘어지셨어요, 안 넘어지셨어요? | (정도) 지금은 괜찮으세요? — 아파요 / 괜찮아요 | — (있어요 → R-06) | STEADI 1번을 사건형으로 각색, 노인실태조사 낙상 문항 |
| `outing_yday` | 매일 · 아침 | 어제 집 밖에 나가셨어요? | 안 나갔어요 (보통) / 나갔어요 (좋음) | 나가셨어요, 집에 계셨어요? | — | — | 생활 반경 척도(LSA), GDS-15 9번 |
| `walk_ok` | 매일 | 걸어 다니시기는 괜찮으세요? | 많이 힘들어요 / 조금 불편해요 / 괜찮아요 | 괜찮으세요, 힘드세요? | (변화) 어제보다 더 힘드세요? — 더 힘들어요 / 비슷해요 / 나아요 | — | K-FRAIL(걷기), STEADI 3번 개념 |
| `dizzy_today` | 매일 | 오늘 어지러우신 적 있으세요? | 많이 어지러웠어요 / 조금요 / 없어요 | 어지러우셨어요, 괜찮으셨어요? | (사건) 지금도 어지러우세요? — 네⚠ / 아니요 | — | STEADI 3·10번 개념 |
| `fall_worry` | 주 1회 (설정에서 켬) | 요즘 넘어질까 봐 걱정되세요? | 많이 걱정돼요 / 조금요 / 아니요 | 많이 걱정되세요, 괜찮으세요? | — | — | STEADI 5번을 참고해 각색 |
| `hold_furniture` | 주 1회 (설정에서 켬) | 집에서 다니실 때 가구나 벽을 짚으세요? | 자주 짚어요 / 가끔요 / 아니요 | 자주 짚으세요, 가끔 짚으세요, 안 짚으세요? | — | — | STEADI 4번을 참고해 각색 |
| `outing_week` | 주 1회 | 이번 주엔 며칠이나 밖에 나가셨어요? | 거의 안 나갔어요 / 한두 번 / 자주 나갔어요 | 자주 나가셨어요, 거의 안 나가셨어요? | — | — | 생활 반경 척도(LSA) |
| `stairs` | 월 1회 | 쉬지 않고 계단 열 개 오르기 힘드세요? | 힘들어요 / 조금 힘들어요 / 괜찮아요 | 힘드세요, 괜찮으세요? | — | — | K-FRAIL(계단) 개념 |

## A.4 복약 (4장)

| id | 빈도·때 | 질문 | 보기 (나쁨 / 좋음) | 되묻기 | 나쁜 답일 때 후속 | 추세 | 근거 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `med_dose_{HHMM}` | 고정 (약 등록 시, 복용 시각 30분 뒤 첫 통화) | {아침·점심·저녁·자기 전} 약은 드셨어요? (약 이름 넣기를 켜면: 아침 혈압약은 드셨어요?) | 아직이요 / 기억이 안 나요 (둘 다 나쁨) / 먹었어요 | 드셨어요, 아직이세요? | ('아직이요'일 때, 원인) 왜 못 드셨어요? — 깜빡했어요 / 약이 없어요 / 불편해서요 | 복약 | NICE 복약 비순응 분류(CG76) |
| `med_supply` | 주 1회 | 드시는 약은 넉넉히 남아 있으세요? | 거의 없어요 / 조금 남았어요 / 넉넉해요 | 넉넉하세요, 거의 없으세요? | — | — | NICE(약이 떨어짐) |
| `med_side` | 주 1회 | 약 드시고 불편한 데 있으세요? | 많이 불편해요 / 조금요 / 없어요 | 불편하세요, 괜찮으세요? | — | — | NICE(부작용 우려), STEADI 10번 개념 |
| `med_missed_week` | 주 1회 | 이번 주에 약 거르신 날 있으세요? | 자주 걸렀어요 / 한두 번 / 없어요 | 거르신 날 있으세요, 없으세요? | — | — | NICE(복용 누락) |

현재 약 유무 기록 예외 템플릿은 `med_applicability`: “현재 드시는 약이 있으세요?” / YES·NO / polarity=null·trend=NONE이다. 약이 없는 프로필의 매 통화 복약 기본 자리에 사용할 수 있다. 등록된 복용 시각 전에는 승인된 약 관리 항목을 선택하며 아직 복용 시간이 안 됐다는 이유로 BAD를 만들지 않는다. 이 추가 항목은 기존 43개 콘텐츠와 별도로 계약 파일에서 정의한다.

**안전:** "기억이 안 나요"에 시스템이 "지금 드세요"라고 하면 두 번 드실 수 있다. 복약 질문 뒤에는 복용을 지시하지 않고, 보호자에게 사실을 전한다(기획서 10.3). 복약 기본 질문은 매 통화1개다. 해당 dose의 적합한 시각이면 복용확인, 시각 전이면 승인된 관리/유무 항목을 사용한다. 별도미확인dose는 추가 요구사항이며 약없음은 MEDICATION_APPLICABILITY로 기록한다. 이전 "첫 통화 하루1장"은 현재 일정 규칙이 아니다(본문5.3).

## A.5 기분 (9장)

| id | 빈도·때 | 질문 | 보기 (나쁨 / 보통 / 좋음) | 되묻기 | 나쁜 답일 때 후속 | 추세 | 근거 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `mood_today` | 매일 · 아침 | 오늘 기분은 어떠세요? | 안 좋아요 / 그저 그래요 / 좋아요 | 좋으세요, 안 좋으세요? | (변화) 어제와 비교하면 어떠세요? — 더 나빠요 / 비슷해요 / 나아요 | 영역 | GDS-15 5·7번, PHQ-2 2번 |
| `mood_evening` | 매일 · 저녁 | 오늘 하루는 어떠셨어요? | 힘들었어요 / 그저 그랬어요 / 좋았어요 | 좋으셨어요, 힘드셨어요? | (원인) 무엇 때문에 힘드셨어요? — 몸이 안 좋아서 / 걱정이 있어서 / 혼자 있어서 | 영역 | GDS-15 5·7번 개념 |
| `talk_yday` | 매일 | 어제 누구랑 이야기 나누신 적 있으세요? (저녁: 오늘 …) | 없어요 (보통) / 있어요 (좋음) | 이야기 나누셨어요, 못 나누셨어요? | — | — | 3문항 외로움 척도 개념(사회적 접촉) |
| `mood_interest` | 주 1회 | 요즘 재미있는 일 있으세요? | 없어요 / 조금 있어요 / 있어요 | 있으세요, 없으세요? | — | — | PHQ-2 1번, GDS-15 2번 |
| `mood_longday` | 주 1회 | 요즘 하루가 길게 느껴지세요? | 자주 그래요 / 가끔요 / 거의 안 그래요 | 자주 그러세요, 가끔 그러세요? | — | — | GDS-15 4번(지루함) |
| `mood_worry` | 주 1회 | 요즘 걱정되는 일 있으세요? | 많아요 / 조금 있어요 / 없어요 | 많으세요, 조금 있으세요, 없으세요? | (자유) 어떤 걱정이세요? — 기록·요약만 | — | GDS-15 6번 |
| `lonely_talk` | 주 1회 (외로움 묶음) | 이야기 나눌 사람이 부족하다고 느끼세요? | 자주 그래요 / 가끔요 / 거의 안 그래요 | 자주 그러세요, 가끔 그러세요? | — | — | 3문항 외로움 척도(Hughes 외 2004) 1번 |
| `lonely_left` | 주 1회 (외로움 묶음) | 혼자 남겨진 것 같다고 느끼실 때가 있으세요? | 자주 그래요 / 가끔요 / 거의 안 그래요 | 자주 그러세요, 가끔 그러세요? | — | — | 같은 척도 2번 |
| `lonely_apart` | 주 1회 (외로움 묶음) | 사람들과 멀어졌다고 느끼실 때가 있으세요? | 자주 그래요 / 가끔요 / 거의 안 그래요 | 자주 그러세요, 가끔 그러세요? | — | — | 같은 척도 3번 |

외로움 세 장은 참고 묶음(`group: loneliness`)이며 현재 마음/사회 영역은 매 통화1개다. 이 묶음의 세 장을 매번 모두 묻지 않는다. "외롭다"는 말을 직접 쓰지 않는 척도의 방식을 따른다.

## A.6 인지·기억 (6장 예시, 매 통화 이 영역1개)

| id | 질문 | 보기 (나쁨 / 보통 / 좋음) | 되묻기 | 근거 |
| --- | --- | --- | --- | --- |
| `mem_appointment` | 요즘 약속을 깜빡하실 때가 있으세요? | 자주 그래요 / 가끔 그래요 / 거의 없어요 | 자주 그러세요, 가끔 그러세요, 거의 없으세요? | SMCQ 7번 관찰 영역 |
| `mem_place` | 요즘 물건 둔 곳이 생각 안 나실 때가 있으세요? | 같음 | 같음 | SMCQ 9번 |
| `mem_lose` | 요즘 물건을 잃어버리실 때가 있으세요? | 같음 | 같음 | SMCQ 10번 |
| `mem_switch` | 가스불이나 전깃불 끄는 걸 깜빡하실 때가 있으세요? | 같음 | 같음 | SMCQ 13번 |
| `mem_phone` | 자주 거는 전화번호가 생각 안 나실 때가 있으세요? | 같음 | 같음 | SMCQ 14번 |
| `mem_date` | 요즘 날짜나 요일이 헷갈리실 때가 있으세요? | 같음 | 같음 | KDSQ-C 1번 (주관형으로 바꿈) |

- 선택적 인지 진단 후속은 없으며 모호한 의미 확인(CLARIFY)과 공통 안전은 적용한다. 정답을 맞히게 하는 질문은 쓰지 않는다.
- 인지 대답 자체의 BAD 연속일/인지점수 규칙은 없다(trend=NONE). 사실기록·R-40 또는 공통 모호R-07/안전은 적용한다. 이번 역할 테스트에서 진단 규칙을 만들지 않는다.
- 질환 입력이 있어도 인지 영역을 기본으로 끄지 않는다. 기록용 승인 문장과 답변 틀을 사용하고 해당 등록 질병의 핵심은 별도로 추가한다.


## 부록 B 시스템 문장과 설정 기본값

| 상황 | 음성/화면 초안 | 계약 |
| --- | --- | --- |
| 첫 통화 | 저는 안부를 확인하는 AI예요. 몇 가지 여쭤볼게요. | aiNoticeVersion 기록 |
| 시작 | 오늘 안부를 여쭤볼게요. | begin audio |
| 되묻기 YESNO | 네, 아니요로 말씀해 주시겠어요? | 카드 의미가 부정 질문이 아닌지 검증 |
| 듣기 실패 | 잘 듣지 못했어요. 한 번만 다시 말씀해 주세요. | RETRY 1회 |
| 안전 확인 | 지금 도움이 필요하세요? 네, 아니요로 말씀해 주세요. | SAFETY |
| 안전 재확인 | 도움이 필요하시면 네, 괜찮으시면 아니요라고 말씀해 주세요. | SAFETY_AGAIN |
| 안전 아니요 | 알겠습니다. 그럼 마저 여쭤볼게요. | 증상이 없다고 단정하지 않음 |
| 안전 알림 요청 | 보호자에게 확인 알림을 요청했어요. 화면에서 전화하실 수 있어요. | delivery 상태 별도 |
| 부드러운 확인 | 요즘 마음이 많이 힘드세요? | SOFT_CHECK 1회 |
| 질문 준비 | 다음 질문을 준비하고 있어요. | WAIT, 듣기/무응답 타이머 없음 |
| 의미 다시 확인 | 질문에 맞는 보기/한 의미를 다시 여쭙는 검증 문장 | CLARIFY, 대상 질문별1회 |
| 의미 미확인 종료 | 대답을 확인하기 어려워 보호자에게 확인을 요청했어요. | R-07·END_CHECK_REQUIRED, 발송/전달상태 별도 |
| 어려움 종료 | 오늘은 대화가 잘 이어지지 않아 여기까지 할게요. | END_DIFFICULTY, 기술 실패 이유 별도 |
| 정상 완료 | 오늘 안부는 여기까지예요. 고맙습니다. | END |
| 재개 | 아까 하던 안부를 이어서 할까요? | start resume |
| 서비스휴지 | 지금은안부확인을쉬고있어요. | 어르신PAUSED·계획가동중지·인프라중단구분, 마지막확인시각표시 |

설정 기본값 중 확정된 제품 방향은 **매 통화 기본 6영역 각각1+질병별핵심+활성 보호자고정**, 모호 최종R-07, 실시간생성이다. 나머지 숫자는 구현 초안이다: timezone Asia/Seoul, 안부시간 최대2·간격3시간, 고정등록 최대5, 선택후속2, 대상 질문별CLARIFY1·RETRY1, 재알림5분×2·최종60분·추가대기10분, 연기30분×하루2, 중단30분, 안전60초·재질문1회연장·총90초/폴링5초, 질문준비10초·질문poll1→2초, 요약20:30, 녹음재생48시간·텍스트90일. 동적 질문 음성/개인화 캐시 기간은Q-09에서 별도 정한다.

주 질문7개·매일꼭3개·목록밖하루1개·인지주1회 상수는 삭제한다. settings schema/application config 한 곳을 사용하고 프론트/테스트 복사 상수를 두지 않는다. 가변 MAIN 수·모호확인·선택후속·안전 예산은 분리한다. 가상 Clock은 시험 프로필에서만 허용한다. 시스템 고정문장/고정질문 TTS 캐시는 현재안에 포함되지만 부록F 전체 사전생성 모드는 포함하지 않는다.

## 부록 C 첫 구현에서 만들어야 하는 계약 파일

| 파일 | 포함할 내용 | 검사 |
| --- | --- | --- |
| packages/contracts/openapi.yaml | 모든 4장 endpoint와 test 프로필10.5 endpoint, operationId, DTO, error, auth, multipart, 202 답변처리/WAIT 질문조회 구분 | lint와 생성 타입 빌드 |
| packages/contracts/schemas/turn.schema.json | questionId·seq·result/unknownReason·alert·WAIT/READY/CLARIFY/종료 union | 서버/프론트 fixture 동시 검증 |
| packages/contracts/schemas/question.schema.json | config·고정 revision·requirement·실제 call_question·state/READY | 과거문장/보기 불변·WAIT에서audio없음 |
| packages/contracts/schemas/job.schema.json | GENERATE_QUESTION/generationKey/questionId/deadlineAt·단계, 기타 type payload/dedup | 워커 lease/버전·기한 검사 |
| packages/catalog/observations.json | 기본 6개·관찰id·trend·허용틀·시간적합성·최근BAD/후속/집계 | 매 통화 기본 6개 및 추세 연결, 인지/약없음 NONE |
| packages/catalog/condition-rules.json | conditionId별 추가 핵심1·허용 observation/frame·fallback·version | 질병추가누락0·일반항목/새진단 규칙 혼입0 |
| packages/catalog/answer-frames.json | 3단계·네/아니요·통증·복약·약유무·자유, optionId/polarity | 약없는 NO=BAD 오류 차단·의미 검증 |
| packages/catalog/catalog.json | 43개 예시/대체 카드의 실제 값·observationId·틀·후속·report | 동일 항목의 단일 예외 대체·검사, 부록F 자동전환 없음 |
| packages/catalog/rules.yaml | R-ID·observation/trend·condition·level·evidence·회복, R-07 미해결/기술실패 구분 | A-04/10/25~28·중복/날짜 경합 |
| packages/catalog/danger.yaml | 현재·시점생략·요즘/자꾸/계속/매일·과거·부정·타인·자해·관용 표현 | 혼합 문장·재확인·오승격 회귀 |
| packages/catalog/consent.json | 고지 문구·문서 버전·주체 | 동의/철회·활성화 |
| packages/catalog/prompts/ | 이해·쓰기·요약, 버전·출력 schema | 고정 평가 세트·근거 검사 |
| backend/src/main/resources/db/migration/ | 컬럼·FK·UNIQUE·인덱스·기본 enum 정책 | 실제 PostgreSQL migration·경합 |
| infra/aws/ · docs/deployment/ | compose/Caddy·DDNS·deploy/stop 계약·리소스/마지막정지/점검 원장·담당·릴리스·방치견적 | P-06·11월deploy/stop·A-21~24·권한/비용·3회 리허설 |
| docs/provider-register.md | 업체·정확 modelId·권리·가격·계정 한도·선정 날짜 | 공식 링크와 실측 결과 |

현재 문서는 위 파일이 생성됐다고 주장하지 않는다. T-03~05에서 계약 파일을 확정하고 두 프론트와 두 백엔드가 같은 버전을 사용한다. 설명 표와 실제 계약이 다르면 PR에서 문서까지 갱신한다.

## 부록 D 참고 자료와 검토 범위

- 현재 동반 요약: [팀원용 요약본](<./team-summary.md>).
- 제품 참고(회의 충돌은v4 우선): [안부 제품기획서 v2](<./product-spec.md>).
- 기준 입력/로컬 전용 비교안: [안부 개발기획서v2.1](<./안부_개발기획서_v2.1.md>).
- 상세 운영: [안부 배포 런북 초안](<./deploy-runbook-draft.md>).
- 이전 기준: [안부 개발기획서v2](<./안부_개발기획서_v2.md>).
- 변경 지침: [Codex 전달 개발기획서 v2.1](<./Claude outputs/codex_전달_개발기획서_v2.1.md>).
- 과거 설계: [안부 개발기획서 v1](<./안부_개발기획서_v1.md>).
- 콘텐츠 후보 근거: [질문 근거 도구 조사](<./어르신 보호 서비스_질문근거_도구조사.md>), [질문 생성·음성 대화 리서치](<./어르신 보호 서비스_질문생성_음성대화_리서치.md>). 해당 자료의 모델·가격·법/라이선스 주장을 이번 판의 확정 사실로 전재하지 않았다.
- 과제 평가표: 사용자가 제공한 [437]spec_evaluation_final_2026.docx.
- 제출 양식: [437]spec_report_2026.docx, [437]spec_ppt_2026.pptx.
- 팀 상호평가: [437]팀원상호평가표-2026.docx.
- 공식 기술 자료는 본문에 연결했다. 실제 배포를목표로하지만Learner Lab권한·사양·견적·기동효과는아직검증하지않았다. 이 문서의 로컬 상대 링크는 GitHub에서 그대로 유지하며 과제 첨부 양식은 별도 파일명으로 참조한다.

버전 기록: 10/03 배포안의 인프라/운영 기준을 이어서,10/04 현재파일v4에 회의M-01~03과 사용자 카테고리 답변을 반영했다. 팀원 요약도 함께 갱신했다. 이전 개발/제품/런북/연구/예제 파일은 보존했다. 구현/배포/측정 완료를 의미하지 않는다.

## 부록 E 등록 입력과 통화 계획 규칙

profileJson/settingsJson은 아래 schema로 공통 관리한다. 입력은 합성 역할테스트 정보다.

| 그룹 | 필드·초안 검증 | 사용 |
| --- | --- | --- |
| 기본 | displayName1~40자, birthYear 선택, 관계/호칭, guardianContact | 화면 표시·호칭, 연락처 외부AI 제외 |
| 건강 | conditionIds 중복없는 배열, OTHER는 안정된conditionId/검사된memo, painPart, sensitiveConsentVersion | 등록질병별 추가핵심 requirement·허용범위/프레임·version |
| 복약 | medicationId, optionalName, doseTimes(HH:mm 배열), includeNameInQuestion=false | 기본복약/별도due dose 계획·doseDate/doseSlot 중복방지 |
| 생활 | walkingAid, fallHistory, nightToilet, chewingDifficulty, livesAlone, eatsAlone, cookingDifficulty, hearingDifficulty | 서버observation 선택·검증된 개인화 문맥, 원인/진단 단정 없음 |
| 시간 | timezone, checkTimes1~2개, 최소간격 | 매 통화 기본 6개 필수. categoryEnabled/인지요일로 기본영역 끄지 않음 |
| 고정 질문 | id/revision·active·text·frame/options·notificationMode/notifyOptionIds, 최대5 초안 | 직접입력 원문 매통화필수, 수정/삭제는 새계획부터 |
| 알림 | notifyEnabled, digestEnabled, digestTime, callDoneEnabled | 종류별 수신설정·하루요약, 생성/발송/읽음 구분 |
| 대화·기간 | timing/vad profileVersion·recording/text/voice retention | 공용 초안 상속, 무제한 사용자변경 불가 |

질병 목록+기타 입력은 팀이 승인한 condition-rules로 묶으며 자유 입력을 LLM이 새 의학 규칙으로 만들지 않는다. 각conditionId는 핵심1개를 요구한다. 등록 질병의 허용 질문 범위와 기록/관찰 틀을 검사하며 목록 외 질병은 승인된 일반 불편/변화 기록 템플릿을 사용한다. 진단·처방 질문을 즉석 창작하지 않는다. 기본 6개과 질병 추가는 별도 requirement다.

| 조건 | 이번안 효과 | 제한 |
| --- | --- | --- |
| 등록질병 | conditionId별 추가 MAIN1 | 기본 6개 대체/누락 금지·진단/복용지시 없음 |
| 부위/관절 불편 | BODY 선택과 해당질병 핵심에 승인된 표현 반영 | 같은질문 반복 방지, 추가 요구사항 보존 |
| 보행/넘어짐 이력 | BODY의 적합 관찰 선택 | 과거/현재 구분·단어만 즉시승격 금지 |
| 수면/화장실 메모 | SLEEP 관찰 선택·근거 있는 개인화 | 원인 단정/기억 환각 없음 |
| 씹기/식사/혼자생활 | MEAL 또는 MOOD_SOCIAL 항목 선택 | 혼자 산다는 사실만 알림 없음 |
| 약등록/약없음 | 매통화 MEDICATION 1개, due 시각에 복용확인·별도dose추가, 없으면유무기록 | NO를미복용BAD로변환하지 않음·복용지시 금지 |
| 인지 관련 입력 | 매통화 MEMORY 1개 기록형 질문 + 등록질병 핵심 별도 | 영역을 끄지 않음·정답퀴즈/인지점수/새진단 없음 |
| 보호자 고정 | 모든 활성 질문 매 통화 추가, 원문/보기 버전 보존 | 임의 재작성/하루1개제한 금지, 허용보기R-41 또는 기록용 |

서버가 effects·예상 MAIN 수·경고·config validation을 돌려주고 프론트가 이를 보여준다. 상태 활성화 전에 검사하지만 전체 실시간 문장을 미리 생성/승인하지 않는다. profile/고정 변경은 config 버전을 올리고 다음 새 통화에 적용한다. 진행 통화의planJson과이미 READY인문장은불변이다.

## 이번 회의 반영 기록(2026-10-04)

| 항목 | 이전 개발안 | 현재 v4·요약 | 관련 절 |
| --- | --- | --- | --- |
| 질문/음성 시점 | 설정 때 전체 생성→검토→TTS | 통화 중 다음 한 질문→검사→TTS, 고정 원문/시스템 캐시 | 3~5·6·7 |
| 필수 구성 |7개상한·영역별빈도·인지주1회 | 매통화6각각1+질병별핵심+고정, 가변MAIN | 3.6·5.1~3·부록E |
| 최종 모호 | UNKNOWN기록만 | 후속확인 1회 뒤 UNKNOWN+R-07 CHECK_REQUIRED·즉시푸시·부분종료 | 3.3·4.4·5.5/7/8·9.3 |
| 화면/통신 | 준비된 질문지/즉시ASK | WAIT 질문조회·READY불변·questionId·생성키·기한 | 3~4·6·부록C |
| 성능/비용 | 다음음성2초·설정시점 생성비용 | p95 8초초안·준비10초기한·통화별생성비용·수량길이재측정 | 1.4·7·9 |
| 이전 방식 | 현재구현 | 부록F 보관만·개발/자동전환 제외 | 부록F·D-19 |

## 로컬안 → 배포안 변경 이력(10/03, 질문 계약은 위 회의 결정 우선)

| 항목 | v2.1 로컬안 | v2.1 배포안 | 남은확인 |
| --- | --- | --- | --- |
| 완료목표 | 로컬 PC/휴대폰 | 실제 AWS공인 주소/휴대폰, PC 종료 시 동작 | 교수 평가 기준 Q-01 |
| 앱실행 | PC Compose | EC2 Compose+Caddy+두PWA빌드+Spring | P-06·메모리/이미지 사양 |
| DB | DockerPostgreSQL | RDS PostgreSQL Single-AZ·private·TLS | 비용/권한 불가 시EC2/EBS축소안 |
| 파일 | LocalObjectStorage | S3ObjectStorage·private·API중계재생 | 역할/삭제/철회실검증 |
| 인증/비동기 | Spring세션·DB jobs | 같은구현·RDS 저장 | Cognito/SQS추가없음 |
| 기기/HTTPS | 같은망·mkcert CA | 개발 PC localhost, 폰은 AWS DDNS/공인 TLS | Q-14 무료 DNS/IP갱신, mkcert 선택 |
| 질문/안전 | 당시 설정시점생성·43예시/대체·60/90초 | 10/04 실시간생성/6+질병+고정/R-07로 대체, 안전60/90 유지 | M-01~03·부록F |
| 스케줄 | PC가동 시간 | 공지한랩가동 시간·계획 정지/장애구분 | 랩 정지 동작 실측Q-16 |
| 배포검증 | 로컬 테스트 | 초기P-06·A-21~24·실제 DB/S3·rollback/복원 | 구현/검증예정 |
| 비용 | 외부AI 중심 | AWS잔액·EC2/RDS/스토리지/주소/전송/로그·도메인 별도 | Q-15 실제견적·예비금 |
| 담당/일정 | 기능19·작업23 | 기능 정책 유지·T-24~27, 운영소유자/EC2·프론트 B/릴리스·백엔드 B/RDS·백엔드 A/S3·프론트 A/폰 | Q-11 공수/범위축소 |
| 기존파일 | 보존 | v2.1·v2·v1·제품모두보존 | 별도비교안으로선택 |
| 이번 변경: 배포 시점 | 초기10월부터AWS기능연결 | 10/9~25 로컬·10/13~20 하루P-06·11/2~8 실제배포 | 0.4·1.4·9.1·10.1·11.2/3 |
| 이번 변경: 10월 비용 | 10월RDS보유/재시작점검 | P-06 종료RDS/시험객체삭제·EC2정지, EBS/주소보유기간 개별재계산 | 10.7·T-24 |
| 이번 변경: 최소흐름 | T-11 하나로로컬/AWS10월판정 | T-11-L 로컬10/25·T-11-A AWS11/8 | 1.4·11.3 |
| 이번 변경: 운영 절차 | 본문상세시간표·일일audit | 본문핵심6규칙·6일확인·주간잔액/$15, 상세는런북 | 10.5~7·새런북 |
| 이번 변경: 담당 | 프론트 A가EC2/DDNS/TLS | 운영소유자호스트/stop/잔액, B=RDS·A=S3·프론트 B=빌드/deploy·프론트 A=폰만 | 11.1·T-24/25/27·Q-11 |
| 이번 변경: 발표/복원 | 중간AWS/조기DB복원 | 11/12 AWS실패시로컬대안·11/30~12/6 DB복원시험 | 11.2·T-19/21 |

검수 반영: 2026-10-04. 현 개발v4와팀원요약의 생성/질문구성/모호알림 및 종속계약을 함께 갱신했다. 인프라·AWS운영 일정/예산 규칙을 유지했다. 다른 문서는 수정하지 않았으며 코드구현/리소스생성/배포/측정은 수행하지 않았다.

## 부록 F 사전 질문 생성·TTS 보관안 — 기록만, 현재 개발 제외

M-03에 따라 이전 접근을 재검토할 수 있도록 남긴다. **현재 기능·API·DB migration·개발 작업·테스트 목표에 포함하지 않는다. 실시간 품질이 나빠졌다고 자동 전환하지 않는다.** 임시 동일항목 예외 템플릿/고정·시스템 음성 캐시는 현재 실시간안의 부분 처리이고 아래 전체 질문지 모드와 다르다.

| 항목 | 이전 방식의 보관 내용 |
| --- | --- |
| 준비 시점 | 보호자 등록/프로필 수정 때 허용 관찰·대답 틀·금지·용량 기준 준비→LLM 개인화 질문 세트 제안 |
| 검토/승인 | schema/항목/보기/문장/참조 근거 검사→보호자 목록 검토·수정·직접 추가·확정 |
| 음성 | 확정된 기본/되묻기/후속 문장 TTS 일괄 준비, textHash/voice/provider/version 캐시 |
| 상태·저장 | 과거 question_sets·active_question_set_id·questionSetId/cardId·GENERATING→DRAFT→RENDERING→ACTIVE/FAILED·이전세트ARCHIVED 구상 |
| 과거 API 구상 | question-sets 생성/검토/확정·카드 수정/재생성·작업조회. 현재4장 계약과 별도로 기록만 보관 |
| 통화 시점 | 서버가 준비된 문장/음성을 골라 재생, STT/보기/이해→규칙·기록·알림·요약. 통화 중 일반 문장/TTS 새 생성 없음 |
| 버전/변경 | 완성된 새 세트만 활성화, 이전ACTIVE를 먼저 비우지 않음. 진행 통화는 시작버전·문장·보기·음성 보존 |
| 실패 | 준비 중 불량 카드는 동일항목 대체→다시검사, 생성/음성실패 이유 표시·활성화 차단 또는 기존정상세트 유지 |
| 예상 이점 | 통화 중 쓰기/TTS 대기·사용량 감소, 보호자 사전문장 확인 가능. 수치는 측정된 사실이 아님 |
| 예상 제약 | 매일 문장/즉시문맥 반영 감소, 설정/승인/버전이행 UX·음성보관 필요. 수정 시 재준비 비용 |

재검토 조건은 현재안 P-04/P-05의 문장 품질·잘못된 질문/대체율·p95/시간초과·통화완료율·API비용이 개선 후에도 팀 기준에 미달하는 경우다. 기록된 측정으로 두 접근을 비교하고 팀의 별도 결정/ADR을 남긴 뒤에만 구현안으로 전환한다. 전환한다면 기본 6개+질병+고정·모호 후속후R-07 등 확정 제품정책은 유지하고,4장API·3장DB·5장동작·6장UI·7장비용/기한·9장검증·11장일정과 요약을 한 번에 갱신한다. 옛7상한·인지주1회·UNKNOWN비승격을 되살리지 않는다.
