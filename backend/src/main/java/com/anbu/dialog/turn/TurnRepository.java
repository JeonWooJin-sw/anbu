package com.anbu.dialog.turn;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.common.contract.NextAction;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import com.anbu.question.api.QuestionSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** 고령자 통화 진행에 필요한 {@code sessions} · {@code session_questions} · {@code answers} 읽기·쓰기. */
@Repository
class TurnRepository {

    record SessionRow(UUID id, UUID elderId, LocalDate checkDate, Instant scheduledAt, SessionStatus status) {
    }

    record QuestionRow(int no, Category category, Disease disease, String text, String audioKey) {
    }

    record AnswerRow(int questionNo, int attempt, String recordingKey, AnswerClassification answer,
                     UnconfirmedReason unconfirmedReason, Boolean risk, NextAction next) {
    }

    private final JdbcTemplate jdbc;

    TurnRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    Optional<SessionRow> findCurrentSession(UUID elderId, LocalDate checkDate) {
        return jdbc.query("""
                SELECT id, elder_id, check_date, scheduled_at, status
                FROM sessions
                WHERE elder_id = ? AND check_date = ? AND status IN ('WAITING', 'IN_PROGRESS')
                ORDER BY scheduled_at DESC
                LIMIT 1""",
                TurnRepository::mapSession, elderId, checkDate).stream().findFirst();
    }

    Optional<SessionRow> findSessionByIdAndElder(UUID sessionId, UUID elderId) {
        return jdbc.query("""
                SELECT id, elder_id, check_date, scheduled_at, status
                FROM sessions
                WHERE id = ? AND elder_id = ?""",
                TurnRepository::mapSession, sessionId, elderId).stream().findFirst();
    }

    /** @return 이번에 통화를 시작했으면 true */
    boolean startSessionIfWaiting(UUID sessionId, Instant startedAt) {
        return jdbc.update("""
                UPDATE sessions
                SET status = ?, started_at = ?
                WHERE id = ? AND status = ?""",
                SessionStatus.IN_PROGRESS.name(), startedAt.atOffset(ZoneOffset.UTC),
                sessionId, SessionStatus.WAITING.name()) == 1;
    }

    /** 진행 중인 세션의 마지막 대답 시각(대답이 없으면 시작 시각). 진행 중이 아니면 비어 있다. */
    Optional<Instant> findLastActivity(UUID sessionId) {
        return jdbc.query("""
                SELECT GREATEST(s.started_at, MAX(a.created_at)) AS last_activity
                FROM sessions s
                LEFT JOIN answers a ON a.session_id = s.id
                WHERE s.id = ? AND s.status = ?
                GROUP BY s.started_at""",
                (rs, rowNum) -> rs.getObject("last_activity", OffsetDateTime.class).toInstant(),
                sessionId, SessionStatus.IN_PROGRESS.name()).stream().findFirst();
    }

    List<QuestionRow> findQuestions(UUID sessionId) {
        return jdbc.query("""
                SELECT no, category, disease, text, audio_key
                FROM session_questions
                WHERE session_id = ?
                ORDER BY no""",
                TurnRepository::mapQuestion, sessionId);
    }

    Optional<QuestionRow> findQuestion(UUID sessionId, int no) {
        return jdbc.query("""
                SELECT no, category, disease, text, audio_key
                FROM session_questions
                WHERE session_id = ? AND no = ?""",
                TurnRepository::mapQuestion, sessionId, no).stream().findFirst();
    }

    int countQuestions(UUID sessionId) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM session_questions WHERE session_id = ?", Integer.class, sessionId);
        return count == null ? 0 : count;
    }

    void updateQuestionAudioKey(UUID sessionId, int no, String audioKey) {
        jdbc.update("UPDATE session_questions SET audio_key = ? WHERE session_id = ? AND no = ?",
                audioKey, sessionId, no);
    }

    /** 질문 음성을 만들지 못해 같은 카테고리의 대체 문장과 미리 만든 음성으로 바꾼다. */
    void replaceQuestionWithFallback(UUID sessionId, int no, String text, String audioKey) {
        jdbc.update("UPDATE session_questions SET text = ?, source = ?, audio_key = ? WHERE session_id = ? AND no = ?",
                text, QuestionSource.FALLBACK.name(), audioKey, sessionId, no);
    }

    Optional<AnswerRow> findAnswer(UUID sessionId, int questionNo, int attempt) {
        return jdbc.query("""
                SELECT question_no, attempt, recording_key, answer, unconfirmed_reason, risk, next
                FROM answers
                WHERE session_id = ? AND question_no = ? AND attempt = ?""",
                TurnRepository::mapAnswer, sessionId, questionNo, attempt).stream().findFirst();
    }

    void insertFailedAnswer(UUID sessionId, int questionNo, int attempt, String recordingKey, Instant createdAt) {
        jdbc.update("""
                INSERT INTO answers (session_id, question_no, attempt, recording_key, created_at)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (session_id, question_no, attempt) DO NOTHING""",
                sessionId, questionNo, attempt, recordingKey, createdAt.atOffset(ZoneOffset.UTC));
    }

    void upsertAnswer(UUID sessionId, int questionNo, int attempt, String recordingKey, String transcript,
                      AnswerClassification answer, UnconfirmedReason unconfirmedReason, boolean risk,
                      NextAction next, Instant createdAt) {
        jdbc.update("""
                INSERT INTO answers (session_id, question_no, attempt, recording_key, transcript, answer, unconfirmed_reason, risk, next, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (session_id, question_no, attempt) DO UPDATE SET
                    recording_key = EXCLUDED.recording_key,
                    transcript = EXCLUDED.transcript,
                    answer = EXCLUDED.answer,
                    unconfirmed_reason = EXCLUDED.unconfirmed_reason,
                    risk = EXCLUDED.risk,
                    next = EXCLUDED.next""",
                sessionId, questionNo, attempt, recordingKey, transcript,
                answer.name(), unconfirmedReason == null ? null : unconfirmedReason.name(),
                risk, next.name(), createdAt.atOffset(ZoneOffset.UTC));
    }

    /** 질문별로 분석이 끝난({@code answer IS NOT NULL}) 가장 마지막 시도만 돌려준다. */
    Map<Integer, AnswerRow> findLatestAnswers(UUID sessionId) {
        List<AnswerRow> rows = jdbc.query("""
                SELECT DISTINCT ON (question_no) question_no, attempt, recording_key, answer, unconfirmed_reason, risk, next
                FROM answers
                WHERE session_id = ? AND answer IS NOT NULL
                ORDER BY question_no, attempt DESC""",
                TurnRepository::mapAnswer, sessionId);
        Map<Integer, AnswerRow> byQuestion = new LinkedHashMap<>();
        for (AnswerRow row : rows) {
            byQuestion.put(row.questionNo(), row);
        }
        return byQuestion;
    }

    void finishSession(UUID sessionId, SessionStatus status, SessionResult result, Instant endedAt) {
        jdbc.update("""
                UPDATE sessions
                SET status = ?, result = ?, ended_at = ?
                WHERE id = ?""",
                status.name(), result == null ? null : result.name(),
                endedAt.atOffset(ZoneOffset.UTC), sessionId);
    }

    void updateQuestionResult(UUID sessionId, int no, QuestionResult result) {
        jdbc.update("UPDATE session_questions SET result = ? WHERE session_id = ? AND no = ?",
                result == null ? null : result.name(), sessionId, no);
    }

    private static SessionRow mapSession(ResultSet rs, int rowNum) throws SQLException {
        return new SessionRow(
                rs.getObject("id", UUID.class),
                rs.getObject("elder_id", UUID.class),
                rs.getObject("check_date", LocalDate.class),
                rs.getObject("scheduled_at", OffsetDateTime.class).toInstant(),
                SessionStatus.valueOf(rs.getString("status")));
    }

    private static QuestionRow mapQuestion(ResultSet rs, int rowNum) throws SQLException {
        String disease = rs.getString("disease");
        return new QuestionRow(
                rs.getInt("no"),
                Category.valueOf(rs.getString("category")),
                disease == null ? null : Disease.valueOf(disease),
                rs.getString("text"),
                rs.getString("audio_key"));
    }

    private static AnswerRow mapAnswer(ResultSet rs, int rowNum) throws SQLException {
        String answer = rs.getString("answer");
        String reason = rs.getString("unconfirmed_reason");
        String next = rs.getString("next");
        return new AnswerRow(
                rs.getInt("question_no"),
                rs.getInt("attempt"),
                rs.getString("recording_key"),
                answer == null ? null : AnswerClassification.valueOf(answer),
                reason == null ? null : UnconfirmedReason.valueOf(reason),
                rs.getObject("risk", Boolean.class),
                next == null ? null : NextAction.valueOf(next));
    }
}
