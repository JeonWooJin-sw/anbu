package com.anbu.schedule.signal;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** 세션별 고령자 알림 기록 (session_reminders). 같은 신호가 두 번 와도 알림이 한 번만 가게 한다. 나중에 받기 기록도 둔다. */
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

    /**
     * 나중에 받기를 남긴다. 첫 알림 기록이 없는 세션(즉시 안부)은 행을 새로 만든다(notified_at은 비운다).
     * 이미 미뤘으면 남기지 않는다(동시에 와도 하나만 남는다). @return 이번에 처음 남겼으면 true
     */
    boolean recordPostponed(UUID sessionId, Instant postponedAt, Instant remindAt) {
        return jdbc.update("""
                INSERT INTO session_reminders (session_id, postponed_at, remind_at) VALUES (?, ?, ?)
                ON CONFLICT (session_id) DO UPDATE SET postponed_at = EXCLUDED.postponed_at, remind_at = EXCLUDED.remind_at
                WHERE session_reminders.postponed_at IS NULL""",
                sessionId, postponedAt.atOffset(ZoneOffset.UTC), remindAt.atOffset(ZoneOffset.UTC)) == 1;
    }

    /** 나중에 받기 기록을 지운다. 다시 알림 예약이 실패했을 때 다시 미룰 수 있게 되돌린다. */
    void clearPostponed(UUID sessionId) {
        jdbc.update("UPDATE session_reminders SET postponed_at = NULL, remind_at = NULL WHERE session_id = ?", sessionId);
    }

    /** 정시 첫 안부 알림 기록이 있는지. 즉시 안부(ring-now) 세션은 없다. */
    boolean isNotified(UUID sessionId) {
        return !jdbc.queryForList("SELECT 1 FROM session_reminders WHERE session_id = ? AND notified_at IS NOT NULL",
                Integer.class, sessionId).isEmpty();
    }

    /** 나중에 받기로 다시 알릴 시각. 미루지 않았으면 비어 있다. */
    Optional<Instant> findRemindAt(UUID sessionId) {
        return jdbc.query("SELECT remind_at FROM session_reminders WHERE session_id = ?",
                        (rs, rowNum) -> rs.getObject("remind_at", OffsetDateTime.class), sessionId)
                .stream().filter(Objects::nonNull).findFirst().map(OffsetDateTime::toInstant);
    }

    /** 나중에 받기 재알림 시각을 남긴다. 미루지 않았거나 이미 남겼으면 남기지 않는다. @return 이번에 처음 남겼으면 true */
    boolean recordPostponeReminded(UUID sessionId, Instant at) {
        return jdbc.update("UPDATE session_reminders SET postpone_reminded_at = ? WHERE session_id = ? AND postponed_at IS NOT NULL AND postpone_reminded_at IS NULL",
                at.atOffset(ZoneOffset.UTC), sessionId) == 1;
    }
}
