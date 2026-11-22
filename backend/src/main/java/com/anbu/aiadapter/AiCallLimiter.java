package com.anbu.aiadapter;

import com.anbu.aiadapter.api.AiUnavailableException;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 외부 AI 하루(UTC) 호출 한도. 모든 서버가 DB의 같은 행을 세므로 서버 수와 재시작에 상관없이 한도가 지켜진다.
 * 한 문장(자동 커밋)으로 세고 바로 끝나므로 외부 호출 중에 트랜잭션을 잡지 않는다.
 */
@Component
public class AiCallLimiter {

    // 오늘 행이 없으면 1로 만들고, 있으면 한도 미만일 때만 1 올린다. 올리지 못하면 결과 행이 없다
    private static final String COUNT_UP = """
            INSERT INTO ai_call_counts (provider, call_date, call_count) VALUES (?, ?, 1)
            ON CONFLICT (provider, call_date)
            DO UPDATE SET call_count = ai_call_counts.call_count + 1
            WHERE ai_call_counts.call_count < ?
            RETURNING call_count""";

    private final JdbcTemplate jdbc;
    private final Clock clock;

    public AiCallLimiter(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /**
     * 호출 1회를 센다. 한도가 비어 있으면 세지 않는다.
     *
     * @throws AiUnavailableException 오늘 한도에 이미 닿았을 때
     */
    public void acquire(String provider, Integer dailyLimit) {
        if (dailyLimit == null) {
            return;
        }
        if (dailyLimit <= 0
                || jdbc.queryForList(COUNT_UP, Integer.class, provider, LocalDate.now(clock), dailyLimit).isEmpty()) {
            throw new AiUnavailableException(provider + " daily limit reached", null);
        }
    }
}
