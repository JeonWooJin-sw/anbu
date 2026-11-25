-- 웹 푸시 구독 (02-design §5.3). 브라우저 하나(endpoint)에 행 하나. 다시 구독하면 소유자와 키를 덮어쓴다.
-- owner_type: ELDER(owner_id = elders.id) · GUARDIAN(owner_id = guardians.id)

CREATE TABLE push_subscriptions (
    id          UUID         NOT NULL,
    owner_type  VARCHAR(16)  NOT NULL,
    owner_id    UUID         NOT NULL,
    endpoint    TEXT         NOT NULL,
    p256dh      TEXT         NOT NULL,
    auth        TEXT         NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE (endpoint)
);
