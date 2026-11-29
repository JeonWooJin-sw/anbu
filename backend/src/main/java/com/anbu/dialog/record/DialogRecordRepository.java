package com.anbu.dialog.record;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import com.anbu.dialog.api.DayAnswers;
import com.anbu.dialog.api.DayStatus;
import com.anbu.dialog.api.SessionRecord;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** 대화 기록 읽기 ({@code sessions}·{@code session_questions}·{@code answers}). */
@Repository
public class DialogRecordRepository {

    private final JdbcTemplate jdbc;

    public DialogRecordRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<SessionRecord> findLastSessionOn(UUID elderId, LocalDate date) {
        return findOneSession("""
                SELECT id, status, result, scheduled_at, started_at, ended_at
                FROM sessions
                WHERE elder_id = ? AND check_date = ?
                ORDER BY scheduled_at DESC
                LIMIT 1""", elderId, date);
    }

    public Optional<SessionRecord> findSession(UUID sessionId) {
        return findOneSession("""
                SELECT id, status, result, scheduled_at, started_at, ended_at
                FROM sessions
                WHERE id = ?""", sessionId);
    }

    private Optional<SessionRecord> findOneSession(String sql, Object... args) {
        List<SessionSummary> rows = jdbc.query(sql,
                (rs, rowNum) -> new SessionSummary(
                        rs.getObject("id", UUID.class),
                        SessionStatus.valueOf(rs.getString("status")),
                        enumOrNull(rs.getString("result"), SessionResult.class),
                        instantOrNull(rs, "scheduled_at"),
                        instantOrNull(rs, "started_at"),
                        instantOrNull(rs, "ended_at")),
                args);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        SessionSummary session = rows.getFirst();
        List<SessionRecord.Answer> answers = findSessionAnswers(session.id());
        return Optional.of(new SessionRecord(
                session.id(), session.status(), session.result(),
                session.scheduledAt(), session.startedAt(), session.endedAt(), answers));
    }

    public List<DayAnswers> findRecentAnswers(UUID elderId, LocalDate from, LocalDate to) {
        List<DaySession> sessions = jdbc.query("""
                SELECT DISTINCT ON (check_date) id, check_date, status
                FROM sessions
                WHERE elder_id = ? AND check_date BETWEEN ? AND ?
                ORDER BY check_date ASC, scheduled_at DESC""",
                (rs, rowNum) -> new DaySession(
                        rs.getObject("id", UUID.class),
                        rs.getObject("check_date", LocalDate.class),
                        SessionStatus.valueOf(rs.getString("status"))),
                elderId, from, to);

        return sessions.stream()
                .map(session -> new DayAnswers(
                        session.date(),
                        session.status(),
                        session.status() == SessionStatus.NO_ANSWER
                                ? List.of()
                                : findDayAnswers(session.id())))
                .toList();
    }

    public List<DayStatus> findDayStatuses(UUID elderId, LocalDate from, LocalDate to) {
        return jdbc.query("""
                SELECT DISTINCT ON (check_date) id, check_date, status, result
                FROM sessions
                WHERE elder_id = ? AND check_date BETWEEN ? AND ?
                ORDER BY check_date ASC, scheduled_at DESC""",
                (rs, rowNum) -> new DayStatus(
                        rs.getObject("check_date", LocalDate.class),
                        rs.getObject("id", UUID.class),
                        SessionStatus.valueOf(rs.getString("status")),
                        enumOrNull(rs.getString("result"), SessionResult.class)),
                elderId, from, to);
    }

    private List<SessionRecord.Answer> findSessionAnswers(UUID sessionId) {
        return jdbc.query("""
                SELECT DISTINCT ON (sq.no) sq.no, sq.category, sq.text, a.transcript, sq.result,
                       a.unconfirmed_reason, a.recording_key, sq.audio_key
                FROM session_questions sq
                JOIN answers a ON a.session_id = sq.session_id AND a.question_no = sq.no
                WHERE sq.session_id = ? AND a.answer IS NOT NULL
                ORDER BY sq.no ASC, a.attempt DESC""",
                (rs, rowNum) -> {
                    QuestionResult result = enumOrNull(rs.getString("result"), QuestionResult.class);
                    UnconfirmedReason reason = result == QuestionResult.UNCONFIRMED
                            ? enumOrNull(rs.getString("unconfirmed_reason"), UnconfirmedReason.class)
                            : null;
                    return new SessionRecord.Answer(
                            rs.getInt("no"),
                            Category.valueOf(rs.getString("category")),
                            rs.getString("text"),
                            Objects.requireNonNullElse(rs.getString("transcript"), ""),
                            result,
                            reason,
                            rs.getString("recording_key"),
                            rs.getString("audio_key"));
                },
                sessionId);
    }

    private List<DayAnswers.Answer> findDayAnswers(UUID sessionId) {
        return jdbc.query("""
                SELECT DISTINCT ON (sq.no) sq.category, sq.disease, a.answer
                FROM session_questions sq
                JOIN answers a ON a.session_id = sq.session_id AND a.question_no = sq.no
                WHERE sq.session_id = ? AND a.answer IS NOT NULL
                ORDER BY sq.no ASC, a.attempt DESC""",
                (rs, rowNum) -> new DayAnswers.Answer(
                        Category.valueOf(rs.getString("category")),
                        enumOrNull(rs.getString("disease"), Disease.class),
                        AnswerClassification.valueOf(rs.getString("answer"))),
                sessionId);
    }

    private static Instant instantOrNull(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static <E extends Enum<E>> E enumOrNull(String value, Class<E> type) {
        return value == null ? null : Enum.valueOf(type, value);
    }

    private record SessionSummary(UUID id, SessionStatus status, SessionResult result,
                                  Instant scheduledAt, Instant startedAt, Instant endedAt) {}

    private record DaySession(UUID id, LocalDate date, SessionStatus status) {}
}
