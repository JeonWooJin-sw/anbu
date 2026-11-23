-- 보호자 로그인 토큰 (03 §1.1: 7일, 갱신 없음). 02 §6 "RDS: 로그인 토큰"
-- 토큰 원문은 저장하지 않고 SHA-256 해시만 둔다. 만료된 행은 조회에서 거른다.
CREATE TABLE guardian_tokens (
    token_hash   varchar(64)  PRIMARY KEY,
    guardian_id  uuid         NOT NULL REFERENCES guardians (id) ON DELETE CASCADE,
    expires_at   timestamptz  NOT NULL,
    created_at   timestamptz  NOT NULL
);
CREATE INDEX ix_guardian_tokens_guardian ON guardian_tokens (guardian_id);
