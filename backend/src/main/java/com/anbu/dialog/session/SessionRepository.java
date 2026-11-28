package com.anbu.dialog.session;

import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.SessionTrigger;
import com.anbu.question.api.GeneratedQuestion;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** {@code sessions}·{@code session_questions} 읽기·쓰기. */
@Repository
class SessionRepository {

    private final JdbcTemplate jdbc;

    SessionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    Optional<UUID> findId(UUID elderId, Instant scheduledAt) {
        return jdbc.queryForList("SELECT id FROM sessions WHERE elder_id = ? AND scheduled_at = ?",
                UUID.class, elderId, scheduledAt.atOffset(ZoneOffset.UTC)).stream().findFirst();
    }

    /** @return 저장했으면 true, 같은 고령자·안부 시각의 세션이 이미 있으면 false */
    boolean insertSession(UUID id, UUID elderId, LocalDate checkDate, Instant scheduledAt, SessionTrigger trigger,
            SessionStatus status) {
        return jdbc.update("""
                INSERT INTO sessions (id, elder_id, check_date, scheduled_at, trigger, status)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (elder_id, scheduled_at) DO NOTHING""",
                id, elderId, checkDate, scheduledAt.atOffset(ZoneOffset.UTC), trigger.name(), status.name()) == 1;
    }

    void insertQuestion(UUID sessionId, GeneratedQuestion question, String audioKey) {
        jdbc.update("""
                INSERT INTO session_questions (session_id, no, category, disease, text, source, audio_key)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                sessionId, question.no(), question.category().name(),
                question.disease() == null ? null : question.disease().name(),
                question.text(), question.source().name(), audioKey);
    }

    Optional<SessionStatus> findStatus(UUID sessionId) {
        return jdbc.queryForList("SELECT status FROM sessions WHERE id = ?", String.class, sessionId)
                .stream().findFirst().map(SessionStatus::valueOf);
    }

    boolean existsForElder(UUID sessionId, UUID elderId) {
        return !jdbc.queryForList("SELECT 1 FROM sessions WHERE id = ? AND elder_id = ?", Integer.class, sessionId, elderId)
                .isEmpty();
    }

    void updateStatus(UUID sessionId, SessionStatus from, SessionStatus to) {
        jdbc.update("UPDATE sessions SET status = ? WHERE id = ? AND status = ?", to.name(), sessionId, from.name());
    }
}
