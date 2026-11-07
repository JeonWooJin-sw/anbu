-- 보호자 설정 저장 (G05 · G06). 근거: 개발기획서 v4 3.2 · 부록 E, 중간 개발기획서 7.1
-- 질병 · 복약 · 안부 시간은 v4의 profile_json 대신 별도 테이블로 둔다 (중간 개발기획서 7.1)

CREATE TABLE guardians (
    id             uuid PRIMARY KEY,
    login_email    varchar(254) NOT NULL UNIQUE,
    password_hash  varchar(255),               -- 로그인(G04) 구현 때 채운다. 평문 금지
    display_name   varchar(40)  NOT NULL,
    phone          varchar(20),
    enabled        boolean      NOT NULL DEFAULT true,
    created_at     timestamptz  NOT NULL
);

CREATE TABLE elders (
    id                         uuid PRIMARY KEY,
    display_name               varchar(40)  NOT NULL,
    birth_year                 integer,
    relationship               varchar(20),     -- 보호자가 부르는 호칭 (어머니, 아버지 …)
    guardian_contact           varchar(20),     -- 어르신 화면의 '보호자 연락'. 외부 AI로 보내지 않는다
    life_memo                  varchar(500),
    timezone                   varchar(40)  NOT NULL DEFAULT 'Asia/Seoul',
    status                     varchar(20)  NOT NULL,  -- SETUP / ACTIVE / PAUSED / DELETING (v4 5.1)
    active_question_config_id  uuid,
    version                    bigint       NOT NULL,
    created_at                 timestamptz  NOT NULL,
    updated_at                 timestamptz  NOT NULL,
    CONSTRAINT ck_elders_status CHECK (status IN ('SETUP', 'ACTIVE', 'PAUSED', 'DELETING'))
);

-- 보호자 ↔ 어르신. 중간에는 OWNER 1명만 쓴다
CREATE TABLE elder_members (
    elder_id     uuid        NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    guardian_id  uuid        NOT NULL REFERENCES guardians (id) ON DELETE CASCADE,
    role         varchar(20) NOT NULL DEFAULT 'OWNER',
    created_at   timestamptz NOT NULL,
    PRIMARY KEY (elder_id, guardian_id)
);
CREATE INDEX ix_elder_members_guardian ON elder_members (guardian_id);

-- 등록 질병 (어르신 : 질병 = N:M). condition_id는 packages/catalog/condition-rules.json의 ID
CREATE TABLE elder_conditions (
    elder_id      uuid         NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    condition_id  varchar(40)  NOT NULL,
    memo          varchar(100),               -- OTHER(기타)일 때만
    PRIMARY KEY (elder_id, condition_id)
);

-- 복약. 중간에는 입력 · 저장만 한다
CREATE TABLE elder_medications (
    elder_id    uuid        NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    position    integer     NOT NULL,
    name        varchar(40) NOT NULL,
    dose_times  time[]      NOT NULL,
    PRIMARY KEY (elder_id, position)
);

-- 안부 시간 (하루 1~2회). 중간에는 1회만 쓰지만 목록으로 저장한다
CREATE TABLE elder_check_times (
    elder_id    uuid    NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    position    integer NOT NULL,
    local_time  time    NOT NULL,
    PRIMARY KEY (elder_id, position)
);

-- 동의 · 고지 기록. 철회해도 행을 지우지 않고 revoked_at을 남긴다
CREATE TABLE consents (
    id                uuid PRIMARY KEY,
    elder_id          uuid        NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    guardian_id       uuid        REFERENCES guardians (id),
    type              varchar(30) NOT NULL,
    document_version  varchar(20) NOT NULL,
    actor             varchar(20) NOT NULL,   -- GUARDIAN / ELDER
    recorded_at       timestamptz NOT NULL,
    revoked_at        timestamptz
);
CREATE INDEX ix_consents_elder ON consents (elder_id);

-- 보호자 고정 질문. 수정하면 revision이 오르고, 통화에는 그 시점 원문이 스냅샷으로 남는다
CREATE TABLE fixed_questions (
    id                 uuid PRIMARY KEY,
    elder_id           uuid         NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    revision           integer      NOT NULL,
    status             varchar(20)  NOT NULL,  -- ACTIVE / INACTIVE / DELETED
    text               varchar(200) NOT NULL,
    answer_frame       varchar(40)  NOT NULL,
    notify_option_ids  text[]       NOT NULL DEFAULT '{}',  -- 고르면 R-41 주의 (최종)
    version            bigint       NOT NULL,
    created_at         timestamptz  NOT NULL,
    updated_at         timestamptz  NOT NULL,
    CONSTRAINT ck_fixed_questions_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'DELETED'))
);
CREATE INDEX ix_fixed_questions_elder ON fixed_questions (elder_id, status);

-- 질문 구성 버전. 통화 계획은 ACTIVE 구성을 스냅샷으로 가져간다. 전체 AI 질문지를 저장하지 않는다
CREATE TABLE question_configs (
    id                      uuid PRIMARY KEY,
    elder_id                uuid        NOT NULL REFERENCES elders (id) ON DELETE CASCADE,
    version                 integer     NOT NULL,
    status                  varchar(20) NOT NULL,  -- DRAFT / ACTIVE / ARCHIVED
    observation_version     integer,
    answer_frame_version    integer,
    condition_rule_version  integer,
    config_json             jsonb       NOT NULL,
    validated_at            timestamptz,
    created_at              timestamptz NOT NULL,
    CONSTRAINT uq_question_configs_version UNIQUE (elder_id, version),
    CONSTRAINT ck_question_configs_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED'))
);
-- 어르신마다 ACTIVE 구성은 하나만
CREATE UNIQUE INDEX uq_question_configs_active ON question_configs (elder_id) WHERE status = 'ACTIVE';

ALTER TABLE elders
    ADD CONSTRAINT fk_elders_active_config
    FOREIGN KEY (active_question_config_id) REFERENCES question_configs (id);
