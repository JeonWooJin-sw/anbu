package com.anbu.dialog.record;

import static org.assertj.core.api.Assertions.assertThat;

import com.anbu.TestcontainersConfiguration;
import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.DayAnswers;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionRecord;
import com.anbu.dialog.api.SessionTrigger;
import com.anbu.question.api.QuestionSource;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** 실제 PostgreSQL에서 대화 기록 조회({@link DialogApi#getLastSessionOn}, {@link DialogApi#getRecentAnswers})를 확인한다. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(TestcontainersConfiguration.class)
class DialogRecordTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 20);

    @Autowired
    DialogApi dialog;

    @Autowired
    JdbcTemplate jdbc;

    UUID elderId;

    @BeforeEach
    void setUp() {
        elderId = UUID.randomUUID();
    }

    @Test
    void 그날_세션이_없으면_비어_있다() {
        UUID otherElder = UUID.randomUUID();
        insertSession(otherElder, DAY, Instant.parse("2026-11-20T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.COMPLETED, SessionResult.NORMAL, null, null);
        insertSession(elderId, DAY.minusDays(1), Instant.parse("2026-11-19T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.COMPLETED, SessionResult.NORMAL, null, null);

        assertThat(dialog.getLastSessionOn(elderId, DAY)).isEmpty();
    }

    @Test
    void 하루에_세션이_여럿이면_마지막_세션을_돌려준다() {
        UUID earlier = insertSession(elderId, DAY, Instant.parse("2026-11-20T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.NO_ANSWER, null, null, null);
        insertQuestion(earlier, 1, Category.SLEEP, null, "잘 주무셨어요?", QuestionResult.NORMAL);

        Instant scheduledAt = Instant.parse("2026-11-20T05:00:00Z");
        Instant startedAt = Instant.parse("2026-11-20T05:01:00Z");
        Instant endedAt = Instant.parse("2026-11-20T05:04:00Z");
        UUID latest = insertSession(elderId, DAY, scheduledAt,
                SessionTrigger.RING_NOW, SessionStatus.COMPLETED, SessionResult.NORMAL, startedAt, endedAt);
        insertQuestion(latest, 1, Category.SLEEP, null, "어젯밤 잘 주무셨어요?", QuestionResult.NORMAL);
        insertAnswer(latest, 1, 1, "잘 잤어요", AnswerClassification.POSITIVE, startedAt.plusSeconds(20));

        assertThat(dialog.getLastSessionOn(elderId, DAY)).contains(new SessionRecord(
                latest, SessionStatus.COMPLETED, SessionResult.NORMAL, scheduledAt, startedAt, endedAt,
                List.of(new SessionRecord.Answer(1, Category.SLEEP, "어젯밤 잘 주무셨어요?", "잘 잤어요",
                        QuestionResult.NORMAL, null, recordingKey(latest, 1, 1), null))));
    }

    @Test
    void 마지막_처리_시도를_고르고_실패와_미응답_질문은_제외하며_질문_순서를_지킨다() {
        Instant scheduledAt = Instant.parse("2026-11-20T00:00:00Z");
        Instant startedAt = Instant.parse("2026-11-20T00:01:00Z");
        UUID sessionId = insertSession(elderId, DAY, scheduledAt,
                SessionTrigger.SCHEDULED, SessionStatus.PARTIAL, SessionResult.CAUTION, startedAt, null);

        // 질문 순서가 섞여 저장돼도 no 오름차순으로 나와야 한다
        insertQuestion(sessionId, 5, Category.CUSTOM, null, "산책은 다녀오셨어요?", null);
        insertQuestion(sessionId, 2, Category.MEAL, null, "아침은 드셨어요?", QuestionResult.UNCONFIRMED);
        insertQuestion(sessionId, 1, Category.PAIN, null, "아픈 곳은 없으세요?", QuestionResult.CAUTION);
        insertQuestion(sessionId, 3, Category.MEDICATION, null, "약은 드셨어요?", null);
        insertQuestion(sessionId, 4, Category.MOOD, null, "기분은 어떠세요?", null);

        // 1번: 재질문(attempt=2)이 attempt=1을 덮는다
        insertAnswer(sessionId, 1, 1, "음...", AnswerClassification.UNCONFIRMED, startedAt.plusSeconds(10));
        insertAnswer(sessionId, 1, 2, "무릎이 좀 아파요", AnswerClassification.NEGATIVE, startedAt.plusSeconds(30));
        // 2번: transcript가 null이면 빈 문자열로 매핑한다
        insertAnswer(sessionId, 2, 1, null, AnswerClassification.UNCONFIRMED, startedAt.plusSeconds(50));
        // 3번: 분석 실패(answer IS NULL)만 있으면 대답한 질문에서 제외한다
        insertAnswer(sessionId, 3, 1, null, null, startedAt.plusSeconds(70));
        // 4번: 아예 대답하지 않은 질문은 제외한다
        // 5번: 처리된 시도(attempt=1) 뒤에 실패 시도(attempt=2, answer IS NULL)가 있어도 처리된 시도를 쓴다
        insertAnswer(sessionId, 5, 1, "네 다녀왔어요", AnswerClassification.POSITIVE, startedAt.plusSeconds(90));
        insertAnswer(sessionId, 5, 2, null, null, startedAt.plusSeconds(100));

        assertThat(dialog.getLastSessionOn(elderId, DAY)).contains(new SessionRecord(
                sessionId, SessionStatus.PARTIAL, SessionResult.CAUTION, scheduledAt, startedAt, null,
                List.of(
                        new SessionRecord.Answer(1, Category.PAIN, "아픈 곳은 없으세요?", "무릎이 좀 아파요",
                                QuestionResult.CAUTION, null, recordingKey(sessionId, 1, 2), null),
                        new SessionRecord.Answer(2, Category.MEAL, "아침은 드셨어요?", "", QuestionResult.UNCONFIRMED,
                                null, recordingKey(sessionId, 2, 1), null),
                        new SessionRecord.Answer(5, Category.CUSTOM, "산책은 다녀오셨어요?", "네 다녀왔어요", null,
                                null, recordingKey(sessionId, 5, 1), null))));
    }

    @Test
    void 기간별_대답은_양끝_포함_날짜순으로_마지막_세션의_최종_분류와_질병을_돌려준다() {
        LocalDate from = LocalDate.of(2026, 11, 18);
        LocalDate to = LocalDate.of(2026, 11, 21);

        // 범위 밖 날짜와 다른 고령자는 제외된다
        UUID beforeRange = insertSession(elderId, from.minusDays(1), Instant.parse("2026-11-17T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.COMPLETED, SessionResult.NORMAL, null, null);
        insertQuestion(beforeRange, 1, Category.SLEEP, null, "잘 주무셨어요?", QuestionResult.NORMAL);
        insertAnswer(beforeRange, 1, 1, "잘 잤어요", AnswerClassification.POSITIVE,
                Instant.parse("2026-11-17T00:01:00Z"));

        UUID afterRange = insertSession(elderId, to.plusDays(1), Instant.parse("2026-11-22T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.COMPLETED, SessionResult.NORMAL, null, null);
        insertQuestion(afterRange, 1, Category.SLEEP, null, "잘 주무셨어요?", QuestionResult.NORMAL);
        insertAnswer(afterRange, 1, 1, "잘 잤어요", AnswerClassification.POSITIVE,
                Instant.parse("2026-11-22T00:01:00Z"));

        UUID otherElderSession = insertSession(UUID.randomUUID(), from, Instant.parse("2026-11-18T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.COMPLETED, SessionResult.NORMAL, null, null);
        insertQuestion(otherElderSession, 1, Category.SLEEP, null, "잘 주무셨어요?", QuestionResult.NORMAL);
        insertAnswer(otherElderSession, 1, 1, "잘 잤어요", AnswerClassification.POSITIVE,
                Instant.parse("2026-11-18T00:01:00Z"));

        // 11-18(from 경계): 세션이 둘이면 마지막 세션만 쓴다 + 재질문 최종 분류 + DISEASE만 disease 있음
        UUID day1Old = insertSession(elderId, from, Instant.parse("2026-11-18T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.NO_ANSWER, null, null, null);
        insertQuestion(day1Old, 1, Category.SLEEP, null, "잘 주무셨어요?", null);

        UUID day1Last = insertSession(elderId, from, Instant.parse("2026-11-18T04:00:00Z"),
                SessionTrigger.RING_NOW, SessionStatus.COMPLETED, SessionResult.CAUTION,
                Instant.parse("2026-11-18T04:01:00Z"), Instant.parse("2026-11-18T04:04:00Z"));
        insertQuestion(day1Last, 1, Category.MEDICATION, null, "약은 드셨어요?", QuestionResult.CAUTION);
        insertQuestion(day1Last, 2, Category.DISEASE, Disease.DIABETES, "혈당은 재 보셨어요?", QuestionResult.NORMAL);
        insertQuestion(day1Last, 3, Category.CUSTOM, null, "산책은 하셨어요?", null);
        insertAnswer(day1Last, 1, 1, "잘 못 들었어", AnswerClassification.UNCONFIRMED,
                Instant.parse("2026-11-18T04:01:20Z"));
        insertAnswer(day1Last, 1, 2, "아직 안 먹었어", AnswerClassification.NEGATIVE,
                Instant.parse("2026-11-18T04:01:40Z"));
        insertAnswer(day1Last, 2, 1, "정상이에요", AnswerClassification.POSITIVE,
                Instant.parse("2026-11-18T04:02:00Z"));
        insertAnswer(day1Last, 3, 1, null, null, Instant.parse("2026-11-18T04:02:20Z"));

        // 11-19: NO_ANSWER → answers는 빈 목록
        insertSession(elderId, LocalDate.of(2026, 11, 19), Instant.parse("2026-11-19T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.NO_ANSWER, null, null, null);

        // 11-20: 세션 없음 → 결과에서 생략된다

        // 11-21(to 경계): PARTIAL, 답한 질문만 포함
        UUID day4 = insertSession(elderId, to, Instant.parse("2026-11-21T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.PARTIAL, SessionResult.NORMAL,
                Instant.parse("2026-11-21T00:01:00Z"), Instant.parse("2026-11-21T00:02:00Z"));
        insertQuestion(day4, 1, Category.SLEEP, null, "잘 주무셨어요?", QuestionResult.NORMAL);
        insertQuestion(day4, 2, Category.DISEASE, Disease.HYPERTENSION, "혈압은 재 보셨어요?", null);
        insertAnswer(day4, 1, 1, "잘 잤어요", AnswerClassification.POSITIVE,
                Instant.parse("2026-11-21T00:01:20Z"));

        assertThat(dialog.getRecentAnswers(elderId, from, to)).containsExactly(
                new DayAnswers(from, SessionStatus.COMPLETED, List.of(
                        new DayAnswers.Answer(Category.MEDICATION, null, AnswerClassification.NEGATIVE),
                        new DayAnswers.Answer(Category.DISEASE, Disease.DIABETES, AnswerClassification.POSITIVE))),
                new DayAnswers(LocalDate.of(2026, 11, 19), SessionStatus.NO_ANSWER, List.of()),
                new DayAnswers(to, SessionStatus.PARTIAL, List.of(
                        new DayAnswers.Answer(Category.SLEEP, null, AnswerClassification.POSITIVE))));
    }

    private UUID insertSession(UUID elderId, LocalDate checkDate, Instant scheduledAt, SessionTrigger trigger,
            SessionStatus status, SessionResult result, Instant startedAt, Instant endedAt) {
        UUID sessionId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO sessions (id, elder_id, check_date, scheduled_at, trigger, status, result, started_at, ended_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                sessionId, elderId, checkDate, scheduledAt.atOffset(ZoneOffset.UTC), trigger.name(), status.name(),
                result == null ? null : result.name(),
                startedAt == null ? null : startedAt.atOffset(ZoneOffset.UTC),
                endedAt == null ? null : endedAt.atOffset(ZoneOffset.UTC));
        return sessionId;
    }

    private void insertQuestion(UUID sessionId, int no, Category category, Disease disease, String text,
            QuestionResult result) {
        jdbc.update("""
                INSERT INTO session_questions (session_id, no, category, disease, text, source, result)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                sessionId, no, category.name(), disease == null ? null : disease.name(),
                text, QuestionSource.LLM.name(), result == null ? null : result.name());
    }

    private void insertAnswer(UUID sessionId, int questionNo, int attempt, String transcript,
            AnswerClassification answer, Instant createdAt) {
        jdbc.update("""
                INSERT INTO answers (session_id, question_no, attempt, recording_key, transcript, answer, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                sessionId, questionNo, attempt,
                recordingKey(sessionId, questionNo, attempt),
                transcript, answer == null ? null : answer.name(), createdAt.atOffset(ZoneOffset.UTC));
    }

    private String recordingKey(UUID sessionId, int questionNo, int attempt) {
        return "recordings/" + elderId + "/" + sessionId + "/" + questionNo + "-" + attempt + ".webm";
    }
}
