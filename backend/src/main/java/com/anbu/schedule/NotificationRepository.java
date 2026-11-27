package com.anbu.schedule;

import com.anbu.common.contract.Category;
import com.anbu.common.contract.NotificationType;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class NotificationRepository {

    private final JdbcTemplate jdbc;

    NotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 알림 기록을 남긴다. 같은 (세션, 규칙, 카테고리)가 이미 있으면 남기지 않는다.
     *
     * @param category 카테고리 알림이 아니면 null
     * @return 이번에 남겼으면 true
     */
    boolean insertIfAbsent(UUID sessionId, UUID elderId, NotificationType type, String rule, Category category,
                           String message, Instant sentAt) {
        return jdbc.update("""
                INSERT INTO notifications (id, session_id, elder_id, type, rule, category, message, sent_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT DO NOTHING
                """,
                UUID.randomUUID(), sessionId, elderId, type.name(), rule, category == null ? null : category.name(),
                message, sentAt.atOffset(ZoneOffset.UTC)) == 1;
    }
}
