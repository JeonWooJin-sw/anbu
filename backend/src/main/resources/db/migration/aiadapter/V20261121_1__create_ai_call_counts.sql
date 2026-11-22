-- AI 어댑터의 하루 호출 수. 서버 여러 대가 같은 한도를 나눠 쓰도록 DB에 센다 (Q-13)
CREATE TABLE ai_call_counts (
    provider   VARCHAR(20) NOT NULL,
    call_date  DATE        NOT NULL,
    call_count INTEGER     NOT NULL,
    PRIMARY KEY (provider, call_date)
);
