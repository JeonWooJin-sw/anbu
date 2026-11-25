-- 보호자 알림 기록 (02-design §5.3). 보내기 전에 먼저 남기고, 이미 있으면 보내지 않는다.
-- type: NotificationType, rule: rules.yaml alerts id(R-10 등), category: 카테고리 알림(R-20~22)일 때만. 시각은 UTC
CREATE TABLE notifications (
    id          UUID         NOT NULL,
    session_id  UUID         NOT NULL REFERENCES sessions (id),
    elder_id    UUID         NOT NULL,
    type        VARCHAR(16)  NOT NULL,
    rule        VARCHAR(8)   NOT NULL,
    category    VARCHAR(20),
    message     TEXT         NOT NULL,
    sent_at     TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (id)
);
-- (session_id, rule, category) 유일 → 같은 알림은 한 번만 간다. category가 없는 알림(R-10 등)도 막도록 NULL을 ''로 본다
CREATE UNIQUE INDEX uq_notifications ON notifications (session_id, rule, COALESCE(category, ''));

-- 세션별 고령자 알림 기록 (03-spec §4.1 재알림). 같은 신호가 두 번 와도 알림이 한 번만 가게 한다.
-- notified_at: 정시 첫 안부 알림, reminded_at: 재알림(10분 뒤). 시각은 UTC
CREATE TABLE session_reminders (
    session_id   UUID         NOT NULL REFERENCES sessions (id),
    notified_at  TIMESTAMPTZ  NOT NULL,
    reminded_at  TIMESTAMPTZ,
    PRIMARY KEY (session_id)
);
