-- 계정 관리 (BE-B, com.anbu.account). 근거: docs/02-design.md §5.3 데이터 모델, docs/03-spec.md §3
-- 공통: 기본 키는 UUID, 시각은 timestamptz(UTC), 열거값은 문자열로 저장한다.

CREATE TABLE guardians (
    id             uuid PRIMARY KEY,
    login_email    varchar(254) NOT NULL UNIQUE,
    password_hash  varchar(255),               -- 로그인 구현 때 채운다. 평문 금지
    display_name   varchar(40)  NOT NULL,
    created_at     timestamptz  NOT NULL
);

-- 기존 elder_members · elder_check_times · consents를 컬럼으로 합쳤다 (02 §5.3)
CREATE TABLE elders (
    id                    uuid PRIMARY KEY,
    guardian_id           uuid         NOT NULL REFERENCES guardians (id) ON DELETE CASCADE,
    display_name          varchar(40)  NOT NULL,
    call_time             time,                     -- 매일 안부 시각 (Asia/Seoul). 설정 저장 전이면 null
    guardian_phone        varchar(20)  NOT NULL,    -- 고령자 화면의 [보호자에게 전화]. 로그·외부 AI로 보내지 않는다
    consent_at            timestamptz  NOT NULL,    -- 건강 정보 수집·이용 동의 시각
    link_code             varchar(6),                 -- 6자리 연결 번호. 연결되면 null
    link_code_expires_at  timestamptz,
    device_token_hash     varchar(64),                -- 기기 토큰의 SHA-256. 원문은 저장하지 않는다
    linked_at             timestamptz,
    created_at            timestamptz  NOT NULL,
    updated_at            timestamptz  NOT NULL
);
CREATE INDEX ix_elders_guardian ON elders (guardian_id);
CREATE INDEX ix_elders_link_code ON elders (link_code) WHERE link_code IS NOT NULL;
CREATE UNIQUE INDEX uq_elders_device_token ON elders (device_token_hash) WHERE device_token_hash IS NOT NULL;

-- 지병 (03 §1.3, 1개 이상). 기존 elder_conditions
CREATE TABLE elder_diseases (
    elder_id  uuid        NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    position  integer     NOT NULL,
    disease   varchar(20) NOT NULL,
    PRIMARY KEY (elder_id, position),
    CONSTRAINT ck_elder_diseases CHECK (disease IN ('HYPERTENSION', 'DIABETES', 'ARTHRITIS'))
);

-- 복약은 이름만 (복약 질문 문장에 쓴다)
CREATE TABLE elder_medications (
    elder_id  uuid        NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    position  integer     NOT NULL,
    name      varchar(40) NOT NULL,
    PRIMARY KEY (elder_id, position)
);

-- 직접 질문. 보호자가 쓴 문장 그대로 묻는다, 최대 5개 (03 §2)
CREATE TABLE custom_questions (
    elder_id  uuid         NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    position  integer      NOT NULL,
    text      varchar(100) NOT NULL,
    PRIMARY KEY (elder_id, position)
);
