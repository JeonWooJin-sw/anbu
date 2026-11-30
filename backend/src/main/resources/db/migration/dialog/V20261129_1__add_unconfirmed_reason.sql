-- UNCONFIRMED 사유(AMBIGUOUS | UNRECOGNIZED)를 저장한다.
-- UNCONFIRMED가 아닌 대답이나 기존 레코드는 NULL이다.
ALTER TABLE answers
    ADD COLUMN unconfirmed_reason VARCHAR(20);
