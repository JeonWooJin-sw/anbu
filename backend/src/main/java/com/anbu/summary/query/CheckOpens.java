package com.anbu.summary.query;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * KPI 보호자 당일 결과 확인 비율 (04 §5.3). 고령자가 대답을 마친 세션을 보호자가 처음 연 시각을 세션마다 한 번만 남긴다.
 * 당일인지는 집계 쿼리가 세션 날짜와 비교해 정한다.
 */
@Component
class CheckOpens {

    private static final Logger log = LoggerFactory.getLogger(CheckOpens.class);

    private final JdbcTemplate jdbc;
    private final Clock clock;

    CheckOpens(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    void record(UUID sessionId) {
        try {
            jdbc.update("INSERT INTO check_opens (session_id, first_opened_at) VALUES (?, ?)"
                            + " ON CONFLICT (session_id) DO NOTHING",
                    sessionId, clock.instant().atOffset(ZoneOffset.UTC));
        } catch (DataAccessException e) {
            // 기록에 실패해도 결과 조회는 그대로 준다
            log.warn("안부 결과 열람 기록 실패 sessionId={}", sessionId, e);
        }
    }
}
