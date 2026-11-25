-- 나중에 받기 기록 (03-spec §4.1 · §4.2). 세션당 한 번만 남긴다.
-- postponed_at: 나중에 받기를 누른 시각, remind_at: 다시 알릴 시각(postponed_at + 30분), postpone_reminded_at: 그 시각의 재알림. 시각은 UTC
-- 즉시 안부(ring-now) 세션은 정시 첫 알림 없이 나중에 받기 때 행이 생기므로 notified_at을 비울 수 있게 한다.
-- notified_at이 비어 있으면 정시 응답 확인이 없는 세션이라, 나중에 받기 재알림만 하고 미응답 확정은 하지 않는다.
ALTER TABLE session_reminders
    ALTER COLUMN notified_at DROP NOT NULL,
    ADD COLUMN postponed_at          TIMESTAMPTZ,
    ADD COLUMN remind_at             TIMESTAMPTZ,
    ADD COLUMN postpone_reminded_at  TIMESTAMPTZ;
