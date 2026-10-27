# 어르신 PWA — 담당 A

React · TypeScript · Vite PWA. 어르신이 알림을 받고 음성으로 대답하는 앱이다.

**들어올 것**
- `useReducer` 대화 상태 머신
  - 상태: IDLE → WAITING_QUESTION → PLAYING → LISTENING → PROCESSING (+ SAFETY · PAUSED · DONE · ERROR)
- Web Audio 녹음 · VAD(말 끝 감지) · 녹음 업로드
- 서비스 워커: 푸시 수신 · 알림 클릭 · 기본 음성 캐시
- 화면 E-00 ~ E-12 (설치 안내 · 연결 · 권한 · 동의 · 시험 통화 · 대기 · 안부 도착 · 대화 · 안전 확인 · 확인 필요 안내 · 이어서 하기 · 완료 · 오류)

**원칙:** 서버가 정한 `next.action`만 실행한다. 질문 종류, 문장, 보기를 앱이 정하지 않는다. 질문이 READY가 된 뒤에만 마이크를 켠다.

**참고:** 개발기획서 v4 4.3 어르신 API · 4.4 WAIT 계약 · 4.5 기기 토큰·오디오 한도 · 6.2 어르신 화면, 연결점 4 · 5 · 7 · 8

> W1에 B가 빈 앱 껍데기를 만들어 머지하면 이 폴더는 A 담당이 된다.
