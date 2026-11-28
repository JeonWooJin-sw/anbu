-- 기억(MEMORY) 질문 삭제 (이슈 #125, 03-spec §2).
-- 세션마다 MEMORY 질문은 1개다. 그 질문과 답을 지우고, 뒤 번호를 한 칸씩 당겨 번호 사이에 빈 자리가 없게 한다.
-- (다음 질문을 "번호 + 1"로 찾으므로 빈 자리가 있으면 통화가 거기서 끝난다.)
-- 질문 음성·녹음 파일은 지우지 않는다. 행이 저장 키(audio_key, recording_key)를 그대로 들고 있어 번호가 바뀌어도 읽힌다.

ALTER TABLE answers DROP CONSTRAINT answers_session_id_question_no_fkey;

CREATE TEMPORARY TABLE memory_questions ON COMMIT DROP AS
    SELECT session_id, no FROM session_questions WHERE category = 'MEMORY';

DELETE FROM answers a USING memory_questions m
    WHERE a.session_id = m.session_id AND a.question_no = m.no;
DELETE FROM session_questions q USING memory_questions m
    WHERE q.session_id = m.session_id AND q.no = m.no;

-- 기본 키 충돌을 피하려고 음수로 한 번 거쳐 한 칸씩 당긴다.
UPDATE session_questions q SET no = -(q.no - 1) FROM memory_questions m
    WHERE q.session_id = m.session_id AND q.no > m.no;
UPDATE session_questions SET no = -no WHERE no < 0;

UPDATE answers a SET question_no = -(a.question_no - 1) FROM memory_questions m
    WHERE a.session_id = m.session_id AND a.question_no > m.no;
UPDATE answers SET question_no = -question_no WHERE question_no < 0;

ALTER TABLE answers ADD CONSTRAINT answers_session_id_question_no_fkey
    FOREIGN KEY (session_id, question_no) REFERENCES session_questions (session_id, no);
