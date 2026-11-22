# 보호자 PWA — 담당 A (프론트엔드)

React · TypeScript · Vite PWA. 보호자가 고령자 건강·복약 정보와 안부 일정을 설정하고 결과를 확인하는 앱이다.

**들어올 것**
- React Router · TanStack Query(서버 상태) · 입력 검증
- 주요 화면 (`02-design.md §6.1` · `03-spec.md §9.3~9.5`)
  - 가입·로그인 · 고령자 등록(지병 3종·동의·질문 추가) · 안부 설정(안부 시각·복약·질문 구성) · 6자리 연결 코드 발급 · 보호자 홈(오늘 상태) · 안부 상세(한 줄 요약·AI 요약·질문별 대답/판정·48시간 음성 재생) · 기간별 이력 조회
- 시연·테스트용 "지금 안부 보내기"(`POST /api/guardian/elders/{elderId}/sessions/ring-now`) 버튼

**참고:** [docs/02-design.md §6.1](../../docs/02-design.md#61-화면-흐름) · [docs/03-spec.md §3, §8, §9.3~9.5](../../docs/03-spec.md), [연결점 1 · 2 · 3 · 10](../../docs/connection-points.md)
