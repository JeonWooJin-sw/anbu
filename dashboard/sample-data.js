/* 예시 데이터 — 화면의 "예시로 보기"에서만 쓴다. 실제 기록은 data.js(자동 생성)에 있다. */
(function () {
  const done = ids => Object.fromEntries(ids.map(i => [i, "done"]));
  const ALL_IDS = window.ANBU_GOALS.goals.map(g => g.id);
  window.ANBU_SAMPLES = [
    {id: "before", label: "시작 전", data: {today: "2026-10-28", status: {}, handoffs: [], stale: [], records: []}},
    {id: "one", label: "한 명 진행", data: {
      today: "2026-10-30", status: {G01: "done", G08: "doing"},
      handoffs: [{from: "B", to: "A", goal: "G08", text: "apps/elder-pwa 껍데기 열어 뒀어요. PWA 설정부터 시작해도 돼요", days: 1}],
      stale: [],
      records: [
        {d: "2026-10-30", t: "16:10", who: "B", kind: "PR", ref: "#3", title: "vite-plugin-pwa 기본 설정", did: "두 앱에 PWA 매니페스트와 서비스 워커 기본값", goals: {G08: "doing"}},
        {d: "2026-10-29", t: "21:40", who: "B", kind: "PR", ref: "#2", title: "명령 한 번에 전원 로컬 기동", did: "compose로 Postgres · 두 앱 기동, README 실행 방법", goals: {G01: "done"},
         handoff: {to: "A", text: "apps/elder-pwa 껍데기 열어 뒀어요. PWA 설정부터 시작해도 돼요"}},
        {d: "2026-10-28", t: "18:05", who: "B", kind: "PR", ref: "#1", title: "모노레포 · 두 앱 껍데기 · CI", did: "pnpm workspace, Vite 두 앱, 기본 CI", goals: {G01: "doing"}}
      ]}},
    {id: "mid", label: "중간쯤", data: {
      today: "2026-11-04",
      status: Object.assign(done(["G01","G02","G03","G12","G19","G20","G05","G06","G08","G10"]), {G09: "blocked", G11: "doing", G13: "doing"}),
      handoffs: [
        {from: "A", to: "B", goal: "G09", text: "iOS 푸시 확인하려면 실제 도메인 HTTPS 주소가 필요해요", days: 2},
        {from: "BEA", to: "A", goal: "G13", text: "/turns 실제로 열렸어요. 목 서버 끄고 붙여 봐도 돼요", days: 0}
      ],
      stale: [{who: "BEA", ref: "#31", title: "질문 검사기 + 대체 문장", days: 3, goal: "G11"}],
      records: [
        {d: "2026-11-04", t: "22:45", who: "BEA", kind: "PR", ref: "#33", title: "/turns 실제 구현 + STT 연결", did: "turnId 멱등, 사전 매칭 → 필요할 때만 LLM", goals: {G13: "doing"},
         handoff: {to: "A", text: "/turns 실제로 열렸어요. 목 서버 끄고 붙여 봐도 돼요"}, ev: "STT 평균 0.8초 (n=40)"},
        {d: "2026-11-03", t: "13:40", who: "A", kind: "막힘", ref: "#30", title: "iOS 홈 화면 앱 푸시 미도착", did: "구독은 성공, 알림 미표시", goals: {G09: "blocked"},
         handoff: {to: "B", text: "iOS 푸시 확인하려면 실제 도메인 HTTPS 주소가 필요해요"}},
        {d: "2026-11-03", t: "20:30", who: "BEB", kind: "PR", ref: "#28", title: "스케줄러 · 통화 생성 · CallPlanService", did: "정시 작업 → 통화 생성 → 3~4턴 계획(기본 · 질병 · 고정)", goals: {G10: "done"}},
        {d: "2026-11-01", t: "22:10", who: "A", kind: "PR", ref: "#26", title: "한 턴 음성 왕복 (목 서버)", did: "녹음 → 업로드 → 응답 mp3 재생, 한 턴 명세 초안", goals: {G19: "done"}, ev: "크롬 · iOS 사파리 각 10회 왕복"},
        {d: "2026-11-01", t: "15:40", who: "B", kind: "PR", ref: "#24", title: "시간 · 질문 구성 설정 화면", did: "하루 1회, 질병 · 고정 질문 미리보기", goals: {G06: "done"}, diff: "고정 질문을 항상 마지막 순서로 둠 (기획서는 미정)"}
      ]}},
    {id: "done", label: "완료", data: {
      today: "2026-12-16", status: done(ALL_IDS), handoffs: [], stale: [],
      records: [
        {d: "2026-12-16", t: "17:00", who: "ALL", kind: "통합", ref: "리허설", title: "최종 리허설 3회 연속 성공", did: "동일 릴리스로 정상 · 예외 · 복구 시나리오", goals: {F08: "done"}},
        {d: "2026-12-12", t: "19:20", who: "BEB", kind: "PR", ref: "#88", title: "규칙 판정 R-20 ~ R-30", did: "연속일 · 14일 기준 규칙과 테스트", goals: {F05: "done"}},
        {d: "2026-12-09", t: "15:10", who: "A", kind: "PR", ref: "#84", title: "안전 확인 화면 · 109 안내", did: "60초 기한 · 재질문 1회 · 즉시 알림 연결", goals: {F03: "done"}},
        {d: "2026-11-12", t: "14:00", who: "ALL", kind: "통합", ref: "중간 발표", title: "중간 발표 · AWS 시연", did: "AWS 주소에서 3~4턴 대화 시연", goals: {G18: "done"}}
      ]}}
  ];
})();
