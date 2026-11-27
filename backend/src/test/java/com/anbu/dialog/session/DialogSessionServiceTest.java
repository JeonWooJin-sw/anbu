package com.anbu.dialog.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.anbu.TestcontainersConfiguration;
import com.anbu.account.api.AccountApi;
import com.anbu.account.api.ElderCallTime;
import com.anbu.account.api.ElderSettings;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionTrigger;
import com.anbu.question.api.GeneratedQuestion;
import com.anbu.question.api.QuestionGenerator;
import com.anbu.question.api.QuestionRequest;
import com.anbu.question.api.QuestionSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

/** 실제 PostgreSQL에서 세션 열기·상태·미응답을 확인한다. 질문 생성과 고령자 설정은 대역을 쓴다. 테스트마다 다른 고령자 ID를 쓴다. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import({TestcontainersConfiguration.class, DialogSessionServiceTest.Stubs.class})
class DialogSessionServiceTest {

    private static final Instant SCHEDULED_AT = Instant.parse("2026-11-22T15:30:00Z"); // 서울 11월 23일 00:30

    @TestConfiguration(proxyBeanMethods = false)
    static class Stubs {

        @Bean
        @Primary
        StubQuestions stubQuestions() {
            return new StubQuestions();
        }

        @Bean
        @Primary
        StubSettings stubSettings() {
            return new StubSettings();
        }
    }

    static class StubQuestions implements QuestionGenerator {
        final List<QuestionRequest> requests = new ArrayList<>();
        List<GeneratedQuestion> result = List.of();
        Runnable whileGenerating = () -> { };

        @Override
        public List<GeneratedQuestion> generateQuestions(QuestionRequest request) {
            requests.add(request);
            whileGenerating.run();
            return result;
        }
    }

    /** 계정 대역: 세션 열기는 설정 조회만 쓴다. */
    static class StubSettings implements AccountApi {
        ElderSettings settings = new ElderSettings(null, List.of(), List.of(), List.of());

        @Override
        public ElderSettings getElderSettings(UUID elderId) {
            return settings;
        }

        @Override
        public UUID resolveElder(String deviceToken) {
            throw new UnsupportedOperationException();
        }

        @Override
        public UUID currentGuardianId() {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isGuardianOf(UUID guardianId, UUID elderId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public UUID getGuardianId(UUID elderId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isDeviceLinked(UUID elderId) {
            throw new UnsupportedOperationException();
        }

        // 일정·알림이 서버를 띄울 때 매일 스케줄을 다시 맞추며 부른다
        @Override
        public List<ElderCallTime> getCallTimes() {
            return List.of();
        }
    }

    @Autowired
    DialogApi dialogSessions;

    @Autowired
    StubQuestions questions;

    @Autowired
    StubSettings settings;

    @Autowired
    JdbcTemplate jdbc;

    @Value("${anbu.storage.dir}")
    Path storageDir;

    UUID elderId;

    @BeforeEach
    void setUp() {
        elderId = UUID.randomUUID();
        questions.requests.clear();
        questions.result = List.of(
                question(1, Category.SLEEP, null, QuestionSource.LLM, "어젯밤 잘 주무셨어요?", "sleep-audio"),
                question(2, Category.DISEASE, Disease.DIABETES, QuestionSource.FALLBACK, "혈당은 재 보셨어요?", null),
                question(3, Category.CUSTOM, null, QuestionSource.CUSTOM, "산책은 다녀오셨어요?", "custom-audio"));
        questions.whileGenerating = () -> { };
        settings.settings = new ElderSettings(elderId, List.of(), List.of(), List.of());
    }

    @Test
    void 세션을_열면_세션과_질문을_기록하고_질문_음성을_저장한다() throws Exception {
        UUID sessionId = dialogSessions.openSession(elderId, SCHEDULED_AT, SessionTrigger.RING_NOW);

        Map<String, Object> session = jdbc.queryForMap("SELECT * FROM sessions WHERE id = ?", sessionId);
        assertThat(session.get("elder_id")).isEqualTo(elderId);
        assertThat(((java.sql.Date) session.get("check_date")).toLocalDate()).isEqualTo(LocalDate.of(2026, 11, 23));
        assertThat(((java.sql.Timestamp) session.get("scheduled_at")).toInstant()).isEqualTo(SCHEDULED_AT);
        assertThat(session.get("trigger")).isEqualTo("RING_NOW");
        assertThat(session.get("status")).isEqualTo("WAITING");

        String key1 = "question-audio/" + sessionId + "/1.mp3";
        String key3 = "question-audio/" + sessionId + "/3.mp3";
        assertThat(jdbc.queryForList(
                "SELECT no, category, disease, text, source, audio_key FROM session_questions WHERE session_id = ? ORDER BY no",
                sessionId))
                .extracting(r -> r.get("no"), r -> r.get("category"), r -> r.get("disease"), r -> r.get("text"),
                        r -> r.get("source"), r -> r.get("audio_key"))
                .containsExactly(
                        tuple(1, "SLEEP", null, "어젯밤 잘 주무셨어요?", "LLM", key1),
                        tuple(2, "DISEASE", "DIABETES", "혈당은 재 보셨어요?", "FALLBACK", null),
                        tuple(3, "CUSTOM", null, "산책은 다녀오셨어요?", "CUSTOM", key3));

        assertThat(Files.readString(storageDir.resolve(key1))).isEqualTo("sleep-audio");
        assertThat(Files.readString(storageDir.resolve(key3))).isEqualTo("custom-audio");
        assertThat(storageDir.resolve("question-audio/" + sessionId + "/2.mp3")).doesNotExist();
    }

    @Test
    void 계정의_고령자_설정을_그대로_질문_생성에_넘긴다() {
        settings.settings = new ElderSettings(elderId, List.of(Disease.ARTHRITIS, Disease.DIABETES), List.of("혈압약"),
                List.of("손주 전화는 받으셨어요?"));

        dialogSessions.openSession(elderId, SCHEDULED_AT, SessionTrigger.SCHEDULED);

        assertThat(questions.requests).containsExactly(new QuestionRequest(List.of(Disease.ARTHRITIS, Disease.DIABETES),
                List.of("혈압약"), List.of("손주 전화는 받으셨어요?")));
    }

    @Test
    void 같은_고령자_같은_시각이면_기존_세션을_돌려준다() {
        UUID first = dialogSessions.openSession(elderId, SCHEDULED_AT, SessionTrigger.SCHEDULED);
        UUID second = dialogSessions.openSession(elderId, SCHEDULED_AT, SessionTrigger.SCHEDULED);

        assertThat(second).isEqualTo(first);
        assertThat(questions.requests).hasSize(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sessions WHERE elder_id = ?", Integer.class, elderId))
                .isEqualTo(1);
    }

    @Test
    void 질문을_만드는_사이_같은_세션이_먼저_저장되면_그_세션을_돌려준다() {
        UUID other = UUID.randomUUID();
        questions.whileGenerating = () -> jdbc.update("""
                INSERT INTO sessions (id, elder_id, check_date, scheduled_at, trigger, status)
                VALUES (?, ?, ?, ?, 'SCHEDULED', 'WAITING')""",
                other, elderId, LocalDate.of(2026, 11, 23), SCHEDULED_AT.atOffset(ZoneOffset.UTC));

        UUID sessionId = dialogSessions.openSession(elderId, SCHEDULED_AT, SessionTrigger.SCHEDULED);

        assertThat(sessionId).isEqualTo(other);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM session_questions WHERE session_id = ?", Integer.class,
                other)).isZero();
    }

    @Test
    void 대기_중인_세션을_미응답으로_기록한다() {
        UUID sessionId = dialogSessions.openSession(elderId, SCHEDULED_AT, SessionTrigger.SCHEDULED);
        assertThat(dialogSessions.getSessionStatus(sessionId)).isEqualTo(SessionStatus.WAITING);

        dialogSessions.markNoAnswer(sessionId);

        assertThat(dialogSessions.getSessionStatus(sessionId)).isEqualTo(SessionStatus.NO_ANSWER);
    }

    @Test
    void 통화가_시작된_세션은_미응답으로_바꾸지_않는다() {
        UUID sessionId = dialogSessions.openSession(elderId, SCHEDULED_AT, SessionTrigger.SCHEDULED);
        jdbc.update("UPDATE sessions SET status = 'IN_PROGRESS' WHERE id = ?", sessionId);

        dialogSessions.markNoAnswer(sessionId);

        assertThat(dialogSessions.getSessionStatus(sessionId)).isEqualTo(SessionStatus.IN_PROGRESS);
    }

    @Test
    void 없는_세션이면_실패한다() {
        UUID unknown = UUID.randomUUID();

        assertThatThrownBy(() -> dialogSessions.getSessionStatus(unknown)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> dialogSessions.markNoAnswer(unknown)).isInstanceOf(NoSuchElementException.class);
    }

    private static GeneratedQuestion question(int no, Category category, Disease disease, QuestionSource source,
            String text, String audio) {
        return new GeneratedQuestion(no, category, disease, source, text,
                audio == null ? null : audio.getBytes(StandardCharsets.UTF_8));
    }
}
