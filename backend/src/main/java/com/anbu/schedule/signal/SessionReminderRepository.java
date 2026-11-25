package com.anbu.schedule.signal;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** 세션별 고령자 알림 기록 (session_reminders). 같은 신호가 두 번 와도 알림이 한 번만 가게 한다. */
@Repository
class SessionReminderRepository {

    private final JdbcTemplate jdbc;

    SessionReminderRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 첫 안부 알림 시각을 남긴다. @return 이번에 처음 남겼으면 true */
    boolean recordNotified(UUID sessionId, Instant at) {
        return jdbc.update("INSERT INTO session_reminders (session_id, notified_at) VALUES (?, ?) ON CONFLICT DO NOTHING",
                sessionId, at.atOffset(ZoneOffset.UTC)) == 1;
    }

    /** 재알림 시각을 남긴다. 첫 알림 기록이 없거나 이미 재알림했으면 남기지 않는다. @return 이번에 처음 남겼으면 true */
    boolean recordReminded(UUID sessionId, Instant at) {
        return jdbc.update("UPDATE session_reminders SET reminded_at = ? WHERE session_id = ? AND reminded_at IS NULL",
                at.atOffset(ZoneOffset.UTC), sessionId) == 1;
    }
}
