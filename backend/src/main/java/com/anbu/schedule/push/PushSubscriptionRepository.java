package com.anbu.schedule.push;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class PushSubscriptionRepository {

    private final JdbcTemplate jdbc;

    PushSubscriptionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    record SubscriptionRow(String endpoint, String p256dh, String auth) {}

    List<SubscriptionRow> findByOwner(PushOwnerType ownerType, UUID ownerId) {
        return jdbc.query("SELECT endpoint, p256dh, auth FROM push_subscriptions WHERE owner_type = ? AND owner_id = ?",
                (rs, i) -> new SubscriptionRow(rs.getString("endpoint"), rs.getString("p256dh"), rs.getString("auth")),
                ownerType.name(), ownerId);
    }

    /** 같은 endpoint가 이미 있으면 소유자와 키를 새 값으로 바꾼다. */
    void upsert(PushOwnerType ownerType, UUID ownerId, String endpoint, String p256dh, String auth, Instant now) {
        jdbc.update("""
                INSERT INTO push_subscriptions (id, owner_type, owner_id, endpoint, p256dh, auth, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (endpoint) DO UPDATE SET
                    owner_type = EXCLUDED.owner_type,
                    owner_id = EXCLUDED.owner_id,
                    p256dh = EXCLUDED.p256dh,
                    auth = EXCLUDED.auth
                """,
                UUID.randomUUID(), ownerType.name(), ownerId, endpoint, p256dh, auth, now.atOffset(ZoneOffset.UTC));
    }
}
