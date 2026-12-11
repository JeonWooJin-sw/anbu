-- 보호자 안부 결과 열람 기록 (KPI 보호자 당일 결과 확인 비율, 04 §5.3).
-- 고령자가 대답을 마친(COMPLETED · PARTIAL) 세션을 보호자가 처음 불러온 시각. 세션마다 한 번만 남긴다. 시각은 UTC
CREATE TABLE check_opens (
    session_id       UUID         NOT NULL,
    first_opened_at  TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (session_id),
    FOREIGN KEY (session_id) REFERENCES sessions (id)
);
