-- 대화 요약 (02-design §5.3). 세션 종료 뒤 비동기로 채운다 (I-05).

CREATE TABLE summaries (
    session_id  UUID         NOT NULL,
    one_line    TEXT,
    summary     TEXT,
    created_at  TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (session_id),
    FOREIGN KEY (session_id) REFERENCES sessions (id)
);
