-- 보호자가 질문별 판정이 틀렸다고 표시한 기록 (KPI 분류 오류 비율, 04 §5.3).
-- 질문마다 한 번만 남긴다. 판정(session_questions.result)은 바꾸지 않는다. 시각은 UTC
CREATE TABLE wrong_result_marks (
    session_id   UUID         NOT NULL,
    question_no  INTEGER      NOT NULL,
    marked_at    TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (session_id, question_no),
    FOREIGN KEY (session_id, question_no) REFERENCES session_questions (session_id, no)
);
