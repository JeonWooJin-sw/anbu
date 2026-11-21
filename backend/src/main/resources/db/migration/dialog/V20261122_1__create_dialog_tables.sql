-- 대화 테이블 (02-design §5.3, 이슈 #32)
-- elder_id 외래 키는 BE-B의 elders 테이블이 main에 들어온 뒤 추가한다.

CREATE TABLE sessions (
    id              UUID         NOT NULL,
    elder_id        UUID         NOT NULL,
    check_date      DATE         NOT NULL,
    scheduled_at    TIMESTAMPTZ  NOT NULL,
    trigger         VARCHAR(20)  NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    result          VARCHAR(20),
    started_at      TIMESTAMPTZ,
    ended_at        TIMESTAMPTZ,
    reminded_at     TIMESTAMPTZ,
    postponed_until TIMESTAMPTZ,
    PRIMARY KEY (id),
    UNIQUE (elder_id, scheduled_at)
);

-- source: LLM | FALLBACK | CUSTOM
CREATE TABLE session_questions (
    session_id UUID         NOT NULL,
    no         INTEGER      NOT NULL,
    category   VARCHAR(20)  NOT NULL,
    disease    VARCHAR(20),
    text       TEXT         NOT NULL,
    source     VARCHAR(20)  NOT NULL,
    audio_key  VARCHAR(255),
    result     VARCHAR(20),
    PRIMARY KEY (session_id, no),
    FOREIGN KEY (session_id) REFERENCES sessions (id)
);

CREATE TABLE answers (
    session_id    UUID         NOT NULL,
    question_no   INTEGER      NOT NULL,
    attempt       INTEGER      NOT NULL,
    recording_key VARCHAR(255) NOT NULL,
    transcript    TEXT,
    answer        VARCHAR(20),
    risk          BOOLEAN,
    next          VARCHAR(20),
    created_at    TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (session_id, question_no, attempt),
    FOREIGN KEY (session_id, question_no) REFERENCES session_questions (session_id, no)
);
