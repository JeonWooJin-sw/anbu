-- KPI 6 분류 오류 비율 (04-execution-plan §5.3)
-- 분모: 기간 · 대상 고령자의 정시(SCHEDULED) 세션에서 판정이 난 질문 수
-- 분자: 그중 보호자가 '판정이 틀렸어요'로 표시한 질문 수
-- 실행 전에 기간과 대상 elder_id 목록(docs/test-runs/participants.md)을 바꾼다.
SELECT count(*)                                                    AS judged,
       count(m.session_id)                                         AS marked_wrong,
       round(100.0 * count(m.session_id) / NULLIF(count(*), 0), 1) AS rate_pct
FROM sessions s
JOIN session_questions q ON q.session_id = s.id AND q.result IS NOT NULL
LEFT JOIN wrong_result_marks m ON m.session_id = q.session_id AND m.question_no = q.no
WHERE s.trigger = 'SCHEDULED'
  AND s.check_date BETWEEN DATE '2026-12-04' AND DATE '2026-12-08'
  AND s.elder_id IN ('00000000-0000-0000-0000-000000000000');
