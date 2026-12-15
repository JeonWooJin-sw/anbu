-- KPI 1 보호자 당일 결과 확인 비율 (04-execution-plan §5.3)
-- 분모: 기간 · 대상 고령자의 정시(SCHEDULED) 세션 중 고령자가 대답을 마친 세션(COMPLETED · PARTIAL)
-- 분자: 그중 보호자가 같은 날(Asia/Seoul) 앱을 열어 그날 결과를 불러온 세션
-- 실행 전에 기간과 대상 elder_id 목록(docs/test-runs/participants.md)을 바꾼다.
SELECT count(*)                                                                         AS answered,
       count(*) FILTER (WHERE (o.first_opened_at AT TIME ZONE 'Asia/Seoul')::date = s.check_date) AS opened_same_day,
       round(100.0 * count(*) FILTER (WHERE (o.first_opened_at AT TIME ZONE 'Asia/Seoul')::date = s.check_date)
             / NULLIF(count(*), 0), 1)                                                  AS rate_pct
FROM sessions s
LEFT JOIN check_opens o ON o.session_id = s.id
WHERE s.trigger = 'SCHEDULED'
  AND s.status IN ('COMPLETED', 'PARTIAL')
  AND s.check_date BETWEEN DATE '2026-12-04' AND DATE '2026-12-08'
  AND s.elder_id IN ('00000000-0000-0000-0000-000000000000');
