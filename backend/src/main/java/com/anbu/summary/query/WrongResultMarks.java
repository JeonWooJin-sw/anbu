package com.anbu.summary.query;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** KPI 분류 오류 비율 (04 §5.3). 보호자가 판정이 틀렸다고 표시한 질문을 질문마다 한 번만 남긴다. 판정은 바꾸지 않는다. */
@Component
class WrongResultMarks {

    private final JdbcTemplate jdbc;
    private final Clock clock;

    WrongResultMarks(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    void mark(UUID sessionId, int questionNo) {
        jdbc.update("INSERT INTO wrong_result_marks (session_id, question_no, marked_at) VALUES (?, ?, ?)"
                        + " ON CONFLICT (session_id, question_no) DO NOTHING",
                sessionId, questionNo, clock.instant().atOffset(ZoneOffset.UTC));
    }
}
