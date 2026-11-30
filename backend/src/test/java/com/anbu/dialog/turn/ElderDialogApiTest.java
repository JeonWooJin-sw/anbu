package com.anbu.dialog.turn;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.AnswerAnalysis;
import com.anbu.aiadapter.api.TtsProvider;
import com.anbu.analysis.api.AnswerAnalyzer;
import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.NextAction;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import com.anbu.dialog.storage.QuestionAudioStorage;
import com.anbu.question.api.SystemAudio;
import com.anbu.schedule.signal.ScheduleSignal;
import com.anbu.schedule.signal.SignalHandler;
import com.anbu.schedule.signal.SignalType;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 03-spec §5.2 고령자 음성 대화 API 4종 통합 테스트 (실제 PostgreSQL · 계정 · 판정). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ElderDialogApiTest.StubConfig.class})
class ElderDialogApiTest {

    // 서울 2026-11-23 00:30 (UTC로는 22일) — Asia/Seoul 날짜 경계도 함께 확인한다
    private static final Instant NOW = Instant.parse("2026-11-22T15:30:00Z");
    private static final LocalDate TODAY_SEOUL = LocalDate.of(2026, 11, 23);

    @TestConfiguration(proxyBeanMethods = false)
    static class StubConfig {

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW);
        }

        @Bean
        @Primary
        StubAnalyzer stubAnalyzer() {
            return new StubAnalyzer();
        }

        @Bean
        @Primary
        StubTts stubTts() {
            return new StubTts();
        }
    }

    static class MutableClock extends Clock {
        private Instant current;

        MutableClock(Instant initial) {
            this.current = initial;
        }

        void set(Instant instant) {
            this.current = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(current, zone);
        }

        @Override
        public Instant instant() {
            return current;
        }
    }

    static class StubAnalyzer implements AnswerAnalyzer {
        final Queue<Supplier<AnswerAnalysis>> responses = new ArrayDeque<>();
        int callCount;

        void reset() {
            responses.clear();
            callCount = 0;
        }

        void enqueue(AnswerAnalysis analysis) {
            responses.add(() -> analysis);
        }

        void enqueueFailure() {
            responses.add(() -> {
                throw new AiUnavailableException("stt down", null);
            });
        }

        @Override
        public AnswerAnalysis analyzeAnswer(String questionText, Category category, byte[] audio, String mimeType) {
            callCount++;
            Supplier<AnswerAnalysis> next = responses.poll();
            if (next == null) {
                return new AnswerAnalysis("네, 괜찮아요", AnswerClassification.POSITIVE, false, null);
            }
            return next.get();
        }
    }

    static class StubTts implements TtsProvider {
        final List<String> calls = new ArrayList<>();
        final List<Double> rates = new ArrayList<>();
        boolean failNext;

        void reset() {
            calls.clear();
            rates.clear();
            failNext = false;
        }

        @Override
        public byte[] synthesize(String text, double speakingRate) {
            calls.add(text);
            rates.add(speakingRate);
            if (failNext) {
                failNext = false;
                throw new AiUnavailableException("tts down", null);
            }
            return ("tts:" + text).getBytes(StandardCharsets.UTF_8);
        }
    }

    private record LinkedElder(UUID elderId, String deviceToken) {
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired QuestionAudioStorage audioStorage;
    @Autowired MutableClock clock;
    @Autowired StubAnalyzer analyzer;
    @Autowired StubTts tts;
    @Autowired SignalHandler signals;

    @Value("${anbu.storage.dir}")
    Path storageDir;

    @BeforeEach
    void setUp() {
        clock.set(NOW);
        analyzer.reset();
        tts.reset();
    }

    @Test
    void 인증_헤더가_없거나_유효하지_않으면_401() throws Exception {
        UUID sessionId = UUID.randomUUID();

        mvc.perform(get("/elder/sessions/current"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        mvc.perform(get("/elder/sessions/current").header("Authorization", "Basic abc"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        mvc.perform(get("/elder/sessions/current").header("Authorization", "Bearer   "))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        mvc.perform(get("/elder/sessions/current").header("Authorization", "Bearer unknown-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        mvc.perform(post("/elder/sessions/" + sessionId + "/start"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        mvc.perform(multipart("/elder/sessions/" + sessionId + "/answers")
                        .file(sampleAudio())
                        .param("questionNo", "1")
                        .param("attempt", "1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        mvc.perform(post("/elder/sessions/" + sessionId + "/end")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"closedByUser\": false}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void 현재_세션은_오늘의_최신_WAITING_또는_IN_PROGRESS만_돌려준다() throws Exception {
        LinkedElder elder = createLinkedElder();

        // 세션 없음 → 모두 null, canPostpone = false
        withToken(get("/elder/sessions/current"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").isEmpty())
                .andExpect(jsonPath("$.status").isEmpty())
                .andExpect(jsonPath("$.scheduledAt").isEmpty())
                .andExpect(jsonPath("$.canPostpone").value(false));

        // 어제 대기 세션 + 오늘 완료 세션은 제외
        insertSession(elder.elderId(), TODAY_SEOUL.minusDays(1), NOW.minusSeconds(7200), SessionStatus.WAITING);
        insertSession(elder.elderId(), TODAY_SEOUL, NOW.minusSeconds(1800), SessionStatus.COMPLETED);
        withToken(get("/elder/sessions/current"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").isEmpty());

        // 오늘 WAITING과 더 늦은 IN_PROGRESS → 최신 세션 반환
        insertSession(elder.elderId(), TODAY_SEOUL, NOW.minusSeconds(600), SessionStatus.WAITING);
        UUID latest = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.IN_PROGRESS);

        withToken(get("/elder/sessions/current"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(latest.toString()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.scheduledAt").value(NOW.toString()))
                .andExpect(jsonPath("$.canPostpone").value(false));
    }

    @Test
    void 나중에_받기는_시작_전이고_아직_미루지_않은_세션에서만_가능하다() throws Exception {
        LinkedElder elder = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.WAITING);

        withToken(get("/elder/sessions/current"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.canPostpone").value(true));

        withToken(post("/elder/sessions/" + sessionId + "/postpone"), elder.deviceToken())
                .andExpect(status().isOk());

        withToken(get("/elder/sessions/current"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId.toString()))
                .andExpect(jsonPath("$.canPostpone").value(false));
    }

    @Test
    void 통화_시작시_누락된_질문_음성을_재생성하고_이미_진행중이면_시작시각을_유지한다() throws Exception {
        LinkedElder elder = createLinkedElder();
        LinkedElder other = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.WAITING);
        insertQuestion(sessionId, 1, Category.SLEEP, "어젯밤 잠은 잘 주무셨어요?", null);
        insertQuestion(sessionId, 2, Category.MEAL, "오늘 식사는 하셨어요?", null);

        // 다른 고령자 세션은 404
        withToken(post("/elder/sessions/" + sessionId + "/start"), other.deviceToken())
                .andExpect(status().isNotFound());

        // 재시도 시 TTS 0.85 속도로 재생성·저장하고 IN_PROGRESS 전환
        String expectedAudio = Base64.getEncoder()
                .encodeToString("tts:어젯밤 잠은 잘 주무셨어요?".getBytes(StandardCharsets.UTF_8));
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuestions").value(2))
                .andExpect(jsonPath("$.question.no").value(1))
                .andExpect(jsonPath("$.question.text").value("어젯밤 잠은 잘 주무셨어요?"))
                .andExpect(jsonPath("$.question.audio").value(expectedAudio));

        assertThat(sessionStatus(sessionId)).isEqualTo("IN_PROGRESS");
        assertThat(tts.rates).contains(0.85);
        String savedKey = jdbc.queryForObject(
                "SELECT audio_key FROM session_questions WHERE session_id = ? AND no = 1", String.class, sessionId);
        assertThat(savedKey).isEqualTo("question-audio/" + sessionId + "/1.mp3");
        assertThat(Files.exists(storageDir.resolve(savedKey))).isTrue();

        // 이미 IN_PROGRESS인 세션에서 다시 start해도 started_at 유지, TTS 재호출 없음
        int ttsCallsBefore = tts.calls.size();
        clock.set(NOW.plusSeconds(120));
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question.no").value(1));

        Instant startedAt = jdbc.queryForObject(
                "SELECT started_at FROM sessions WHERE id = ?", Timestamp.class, sessionId).toInstant();
        assertThat(startedAt).isEqualTo(NOW);
        assertThat(tts.calls).hasSize(ttsCallsBefore);
    }

    @Test
    void 통화_중_마지막_대답_뒤_10분_동안_대답이_없으면_부분_완료로_닫는다() throws Exception {
        LinkedElder elder = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.WAITING);
        String q1Key = audioStorage.saveQuestionAudio(sessionId, 1, "q1-mp3".getBytes(StandardCharsets.UTF_8));
        insertQuestion(sessionId, 1, Category.SLEEP, "어젯밤 잠은 잘 주무셨어요?", q1Key);
        insertQuestion(sessionId, 2, Category.PAIN, "아프거나 불편한 곳이 있으세요?", null);
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk());

        clock.set(NOW.plusSeconds(60));
        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("QUESTION"));

        // 시작 10분 뒤 확인: 마지막 대답(1분)에서 10분이 아직 안 지났으면 그대로 둔다
        ScheduleSignal check = new ScheduleSignal(SignalType.CHECK_CALL_IDLE, elder.elderId(), sessionId,
                NOW.plusSeconds(600));
        clock.set(NOW.plusSeconds(600));
        signals.handle(check);
        assertThat(sessionStatus(sessionId)).isEqualTo("IN_PROGRESS");

        // 마지막 대답 10분 뒤: 답한 데까지 판정하고 부분 완료로 닫는다
        clock.set(NOW.plusSeconds(660));
        signals.handle(check);
        assertThat(sessionStatus(sessionId)).isEqualTo("PARTIAL");
        assertThat(jdbc.queryForObject(
                "SELECT result FROM session_questions WHERE session_id = ? AND no = 1", String.class, sessionId))
                .isEqualTo("NORMAL");

        // 이미 닫힌 통화에 다시 와도 아무것도 하지 않는다
        signals.handle(check);
        assertThat(sessionStatus(sessionId)).isEqualTo("PARTIAL");
    }

    @Test
    void 말소리가_없다고_보낸_대답은_분석하지_않고_재질문한다() throws Exception {
        LinkedElder elder = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.WAITING);
        String q1Key = audioStorage.saveQuestionAudio(sessionId, 1, "q1-mp3".getBytes(StandardCharsets.UTF_8));
        insertQuestion(sessionId, 1, Category.SLEEP, "어젯밤 잠은 잘 주무셨어요?", q1Key);
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk());

        mvc.perform(multipart("/elder/sessions/" + sessionId + "/answers")
                        .file(sampleAudio())
                        .param("questionNo", "1")
                        .param("attempt", "1")
                        .param("noSpeech", "true")
                        .header("Authorization", "Bearer " + elder.deviceToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("RETRY"))
                .andExpect(jsonPath("$.question.no").value(1));

        assertThat(analyzer.callCount).isZero();
        assertThat(jdbc.queryForObject(
                "SELECT answer FROM answers WHERE session_id = ? AND question_no = 1 AND attempt = 1",
                String.class, sessionId)).isEqualTo("UNCONFIRMED");
    }

    @Test
    void 모호한_대답은_재질문하지_않고_다음_질문으로_넘어간다() throws Exception {
        LinkedElder elder = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.WAITING);
        String q1Key = audioStorage.saveQuestionAudio(sessionId, 1, "q1-mp3".getBytes(StandardCharsets.UTF_8));
        insertQuestion(sessionId, 1, Category.MOOD, "오늘 기분은 좀 어떠세요?", q1Key);
        insertQuestion(sessionId, 2, Category.PAIN, "아프거나 불편한 곳이 있으세요?", null);
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk());

        analyzer.enqueue(new AnswerAnalysis("그냥 그래요", AnswerClassification.UNCONFIRMED, false,
                UnconfirmedReason.AMBIGUOUS));
        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("QUESTION"))
                .andExpect(jsonPath("$.notice").isEmpty())
                .andExpect(jsonPath("$.question.no").value(2));

        assertThat(jdbc.queryForMap(
                "SELECT answer, unconfirmed_reason, next FROM answers"
                        + " WHERE session_id = ? AND question_no = 1 AND attempt = 1", sessionId))
                .containsEntry("answer", "UNCONFIRMED")
                .containsEntry("unconfirmed_reason", "AMBIGUOUS")
                .containsEntry("next", "QUESTION");
    }

    @Test
    void 진행_중_세션의_통화_시작은_답이_끝나지_않은_첫_질문을_돌려준다() throws Exception {
        LinkedElder elder = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.IN_PROGRESS);
        insertQuestion(sessionId, 1, Category.SLEEP, "어젯밤 잠은 잘 주무셨어요?", null);
        insertQuestion(sessionId, 2, Category.MEAL, "오늘 식사는 하셨어요?", null);
        insertQuestion(sessionId, 3, Category.PAIN, "아프거나 불편한 곳이 있으세요?", null);

        // 2번까지 답했으면 3번
        insertAnswer(sessionId, 1, 1, NextAction.QUESTION);
        insertAnswer(sessionId, 2, 1, NextAction.QUESTION);
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuestions").value(3))
                .andExpect(jsonPath("$.question.no").value(3));

        // 3번의 마지막 시도가 RETRY면 3번을 다시 묻는다
        insertAnswer(sessionId, 3, 1, NextAction.RETRY);
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question.no").value(3));

        // 모두 답했으면 마지막 질문
        insertAnswer(sessionId, 3, 2, NextAction.END);
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question.no").value(3));
    }

    @Test
    void 재질문_멱등_재전송과_전체_응답_후_COMPLETED_종료() throws Exception {
        LinkedElder elder = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.WAITING);
        String q1Key = audioStorage.saveQuestionAudio(sessionId, 1, "q1-mp3".getBytes(StandardCharsets.UTF_8));
        insertQuestion(sessionId, 1, Category.SLEEP, "어젯밤 잠은 잘 주무셨어요?", q1Key);
        insertQuestion(sessionId, 2, Category.PAIN, "아프거나 불편한 곳이 있으세요?", null);

        // WAITING 상태에서 대답 제출은 400 VALIDATION_FAILED
        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

        // 통화 시작
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk());

        // 잘못된 입력값(attempt=3, 존재하지 않는 questionNo) → 400
        submitAnswer(elder.deviceToken(), sessionId, 1, 3, sampleAudio())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        submitAnswer(elder.deviceToken(), sessionId, 99, 1, sampleAudio())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

        // Q1 attempt 1: UNCONFIRMED → RETRY + 안내 + 같은 질문 (안내는 미리 만든 음성이라 TTS가 죽어 있어도 200)
        tts.failNext = true;
        analyzer.enqueue(new AnswerAnalysis("", AnswerClassification.UNCONFIRMED, false, UnconfirmedReason.UNRECOGNIZED));
        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("RETRY"))
                .andExpect(jsonPath("$.notice.text").value(SystemAudio.RETRY_NOTICE))
                .andExpect(jsonPath("$.notice.audio").value(base64(stored("notice-retry"))))
                .andExpect(jsonPath("$.question.no").value(1))
                .andExpect(jsonPath("$.question.text").value("어젯밤 잠은 잘 주무셨어요?"));
        assertThat(tts.failNext).isTrue();
        tts.failNext = false;
        assertThat(Files.exists(storageDir.resolve(
                "recordings/" + elder.elderId() + "/" + sessionId + "/1-1.webm"))).isTrue();

        // Q1 attempt 1 재전송(멱등성): 다시 분석하지 않고 저장된 RETRY 반환
        int callsAfterQ1A1 = analyzer.callCount;
        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("RETRY"))
                .andExpect(jsonPath("$.notice.text").value(SystemAudio.RETRY_NOTICE))
                .andExpect(jsonPath("$.question.no").value(1));
        assertThat(analyzer.callCount).isEqualTo(callsAfterQ1A1);

        // Q1 attempt 2: POSITIVE → QUESTION (Q2 음성 없으면 재생성)
        analyzer.enqueue(new AnswerAnalysis("잘 잤어요", AnswerClassification.POSITIVE, false, null));
        submitAnswer(elder.deviceToken(), sessionId, 1, 2, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("QUESTION"))
                .andExpect(jsonPath("$.notice").isEmpty())
                .andExpect(jsonPath("$.question.no").value(2))
                .andExpect(jsonPath("$.question.text").value("아프거나 불편한 곳이 있으세요?"))
                .andExpect(jsonPath("$.question.audio").isNotEmpty());

        // Q1 attempt 2 재전송(멱등성)
        int callsAfterQ1A2 = analyzer.callCount;
        submitAnswer(elder.deviceToken(), sessionId, 1, 2, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("QUESTION"))
                .andExpect(jsonPath("$.question.no").value(2));
        assertThat(analyzer.callCount).isEqualTo(callsAfterQ1A2);

        // Q2 attempt 1 (마지막 질문): NEGATIVE → END
        analyzer.enqueue(new AnswerAnalysis("무릎이 아파요", AnswerClassification.NEGATIVE, false, null));
        submitAnswer(elder.deviceToken(), sessionId, 2, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("END"))
                .andExpect(jsonPath("$.notice").isEmpty())
                .andExpect(jsonPath("$.question").isEmpty());

        // 대화 종료 → COMPLETED, 판정 결과 저장 (Q1 NORMAL, Q2 CAUTION → 세션 CAUTION)
        clock.set(NOW.plusSeconds(180));
        withToken(post("/elder/sessions/" + sessionId + "/end")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"closedByUser\": false}"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.answeredCount").value(2));

        Map<String, Object> session = jdbc.queryForMap("SELECT status, result, ended_at FROM sessions WHERE id = ?",
                sessionId);
        assertThat(session.get("status")).isEqualTo("COMPLETED");
        assertThat(session.get("result")).isEqualTo("CAUTION");
        assertThat(((Timestamp) session.get("ended_at")).toInstant()).isEqualTo(NOW.plusSeconds(180));

        List<String> questionResults = jdbc.queryForList(
                "SELECT result FROM session_questions WHERE session_id = ? ORDER BY no", String.class, sessionId);
        assertThat(questionResults).containsExactly("NORMAL", "CAUTION");
    }

    @Test
    void 분석_실패_첫번째는_503_재시도도_실패하면_UNCONFIRMED로_다음_질문으로_넘어간다() throws Exception {
        LinkedElder elder = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.IN_PROGRESS);
        String q1Key = audioStorage.saveQuestionAudio(sessionId, 1, "q1".getBytes(StandardCharsets.UTF_8));
        String q2Key = audioStorage.saveQuestionAudio(sessionId, 2, "q2".getBytes(StandardCharsets.UTF_8));
        insertQuestion(sessionId, 1, Category.SLEEP, "질문 1", q1Key);
        insertQuestion(sessionId, 2, Category.MEAL, "질문 2", q2Key);

        // 1차 실패 → 503 TRY_AGAIN + answer가 null인 행 저장
        analyzer.enqueueFailure();
        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("TRY_AGAIN"));

        Map<String, Object> failedRow = jdbc.queryForMap(
                "SELECT answer, next, recording_key FROM answers WHERE session_id = ? AND question_no = 1 AND attempt = 1",
                sessionId);
        assertThat(failedRow.get("answer")).isNull();
        assertThat(failedRow.get("next")).isNull();
        assertThat(failedRow.get("recording_key")).isEqualTo(
                "recordings/" + elder.elderId() + "/" + sessionId + "/1-1.webm");

        // 2차 실패 → 200, UNCONFIRMED 기록 후 다음 질문
        analyzer.enqueueFailure();
        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("QUESTION"))
                .andExpect(jsonPath("$.notice").isEmpty())
                .andExpect(jsonPath("$.question.no").value(2));

        Map<String, Object> fallbackRow = jdbc.queryForMap(
                "SELECT transcript, answer, risk, next FROM answers WHERE session_id = ? AND question_no = 1 AND attempt = 1",
                sessionId);
        assertThat(fallbackRow.get("transcript")).isEqualTo("");
        assertThat(fallbackRow.get("answer")).isEqualTo("UNCONFIRMED");
        assertThat(fallbackRow.get("risk")).isEqualTo(false);
        assertThat(fallbackRow.get("next")).isEqualTo("QUESTION");

        // 마지막 질문도 2회 연속 실패하면 UNCONFIRMED 후 END
        analyzer.enqueueFailure();
        submitAnswer(elder.deviceToken(), sessionId, 2, 1, sampleAudio())
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("TRY_AGAIN"));
        analyzer.enqueueFailure();
        submitAnswer(elder.deviceToken(), sessionId, 2, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("END"))
                .andExpect(jsonPath("$.notice").isEmpty())
                .andExpect(jsonPath("$.question").isEmpty());
    }

    @Test
    void 질문_음성을_두번_다_만들지_못하면_기본_질문은_대체_문장으로_바꾸고_약_이름_질문과_직접_질문은_빈_음성으로_이어진다()
            throws Exception {
        LinkedElder elder = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.WAITING);
        insertQuestion(sessionId, 1, Category.SLEEP, "어젯밤 잠은 어떠셨어요?", null);
        insertQuestion(sessionId, 2, Category.MEDICATION, "오늘 혈압약은 챙겨 드셨나요?", null);
        insertQuestion(sessionId, 3, Category.CUSTOM, "손주 전화는 받으셨어요?", null);

        // 기본 질문: 같은 카테고리의 대체 문장과 미리 만든 음성으로 바꿔 묻고 그날 기록에도 남긴다
        tts.failNext = true;
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question.text").value("어젯밤에는 잠을 잘 주무셨나요?"))
                .andExpect(jsonPath("$.question.audio").value(base64(stored("fallback-SLEEP"))));
        Map<String, Object> first = jdbc.queryForMap(
                "SELECT text, source, audio_key FROM session_questions WHERE session_id = ? AND no = 1", sessionId);
        assertThat(first.get("text")).isEqualTo("어젯밤에는 잠을 잘 주무셨나요?");
        assertThat(first.get("source")).isEqualTo("FALLBACK");
        assertThat(first.get("audio_key")).isEqualTo("question-audio/" + sessionId + "/1.mp3");
        assertThat(Files.readAllBytes(storageDir.resolve((String) first.get("audio_key"))))
                .isEqualTo(stored("fallback-SLEEP"));

        // 약 이름이 들어간 질문: 문장은 그대로, 음성 없이 이어진다
        tts.failNext = true;
        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("QUESTION"))
                .andExpect(jsonPath("$.question.text").value("오늘 혈압약은 챙겨 드셨나요?"))
                .andExpect(jsonPath("$.question.audio").value(""));

        // 직접 질문: 문장은 그대로, 음성 없이 이어지고 통화는 끝까지 간다
        tts.failNext = true;
        submitAnswer(elder.deviceToken(), sessionId, 2, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("QUESTION"))
                .andExpect(jsonPath("$.question.text").value("손주 전화는 받으셨어요?"))
                .andExpect(jsonPath("$.question.audio").value(""));
        submitAnswer(elder.deviceToken(), sessionId, 3, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("END"));
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM session_questions WHERE session_id = ? AND source = 'FALLBACK'",
                Integer.class, sessionId)).isEqualTo(1);
    }

    @Test
    void 위험_발언_감지시_즉시_판정하고_세션을_닫고_미리_만든_안내_음성을_보낸다() throws Exception {
        LinkedElder elder = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.IN_PROGRESS);
        String q1Key = audioStorage.saveQuestionAudio(sessionId, 1, "q1".getBytes(StandardCharsets.UTF_8));
        String q2Key = audioStorage.saveQuestionAudio(sessionId, 2, "q2".getBytes(StandardCharsets.UTF_8));
        insertQuestion(sessionId, 1, Category.PAIN, "아픈 곳이 있으세요?", q1Key);
        insertQuestion(sessionId, 2, Category.MEAL, "식사는 하셨어요?", q2Key);

        analyzer.enqueue(new AnswerAnalysis("넘어져서 못 일어나겠어", AnswerClassification.NEGATIVE, true, null));
        tts.failNext = true; // 안내 음성은 합성하지 않고 미리 만든 음성을 쓴다

        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("END"))
                .andExpect(jsonPath("$.notice.text").value(SystemAudio.RISK_END_NOTICE))
                .andExpect(jsonPath("$.notice.audio").value(base64(stored("notice-risk-end"))))
                .andExpect(jsonPath("$.question").isEmpty());
        assertThat(tts.failNext).isTrue();

        Map<String, Object> session = jdbc.queryForMap(
                "SELECT status, result, ended_at FROM sessions WHERE id = ?", sessionId);
        assertThat(session.get("status")).isEqualTo("PARTIAL");
        assertThat(session.get("result")).isEqualTo("DANGER");
        assertThat(session.get("ended_at")).isNotNull();

        List<String> questionResults = jdbc.queryForList(
                "SELECT result FROM session_questions WHERE session_id = ? ORDER BY no", String.class, sessionId);
        assertThat(questionResults).containsExactly("DANGER", null);

        // 이미 닫힌 세션에 end·answers 요청 → 409 SESSION_ENDED
        withToken(post("/elder/sessions/" + sessionId + "/end")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"closedByUser\": false}"), elder.deviceToken())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SESSION_ENDED"));
        submitAnswer(elder.deviceToken(), sessionId, 2, 1, sampleAudio())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SESSION_ENDED"));
    }

    @Test
    void 중간_종료시_PARTIAL로_저장되고_이후_요청은_409_SESSION_ENDED() throws Exception {
        LinkedElder elder = createLinkedElder();
        LinkedElder other = createLinkedElder();
        UUID sessionId = insertSession(elder.elderId(), TODAY_SEOUL, NOW, SessionStatus.IN_PROGRESS);
        String q1Key = audioStorage.saveQuestionAudio(sessionId, 1, "q1".getBytes(StandardCharsets.UTF_8));
        String q2Key = audioStorage.saveQuestionAudio(sessionId, 2, "q2".getBytes(StandardCharsets.UTF_8));
        insertQuestion(sessionId, 1, Category.SLEEP, "질문 1", q1Key);
        insertQuestion(sessionId, 2, Category.MEAL, "질문 2", q2Key);

        // 남의 세션은 404, closedByUser 누락은 400
        withToken(post("/elder/sessions/" + sessionId + "/end")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"closedByUser\": true}"), other.deviceToken())
                .andExpect(status().isNotFound());
        withToken(post("/elder/sessions/" + sessionId + "/end")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"), elder.deviceToken())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

        analyzer.enqueue(new AnswerAnalysis("잘 잤어요", AnswerClassification.POSITIVE, false, null));
        submitAnswer(elder.deviceToken(), sessionId, 1, 1, sampleAudio())
                .andExpect(status().isOk());

        withToken(post("/elder/sessions/" + sessionId + "/end")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"closedByUser\": true}"), elder.deviceToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIAL"))
                .andExpect(jsonPath("$.answeredCount").value(1));

        Map<String, Object> session = jdbc.queryForMap(
                "SELECT status, result FROM sessions WHERE id = ?", sessionId);
        assertThat(session.get("status")).isEqualTo("PARTIAL");
        assertThat(session.get("result")).isEqualTo("NORMAL");

        // 종료 후 start·answers·end 모두 409 SESSION_ENDED
        withToken(post("/elder/sessions/" + sessionId + "/start"), elder.deviceToken())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SESSION_ENDED"));
        submitAnswer(elder.deviceToken(), sessionId, 2, 1, sampleAudio())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SESSION_ENDED"));
        withToken(post("/elder/sessions/" + sessionId + "/end")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"closedByUser\": true}"), elder.deviceToken())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SESSION_ENDED"));
    }

    // ---- 도우미 ----

    private LinkedElder createLinkedElder() throws Exception {
        String email = "g-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/guardian/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"password1\",\"name\":\"보호자\"}".formatted(email)))
                .andExpect(status().isCreated());
        String guardianToken = JsonPath.read(mvc.perform(post("/guardian/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"password1\"}".formatted(email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.accessToken");
        String registered = mvc.perform(post("/guardian/elders")
                        .header("Authorization", "Bearer " + guardianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"이고령\",\"guardianPhone\":\"010-0000-0000\",\"diseases\":[\"HYPERTENSION\"],\"consent\":true}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String code = JsonPath.read(registered, "$.linkCode");
        String linked = mvc.perform(post("/elder/link")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"%s\"}".formatted(code)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return new LinkedElder(
                UUID.fromString(JsonPath.read(linked, "$.elderId")),
                JsonPath.read(linked, "$.deviceToken"));
    }

    private UUID insertSession(UUID elderId, LocalDate checkDate, Instant scheduledAt, SessionStatus status) {
        UUID sessionId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO sessions (id, elder_id, check_date, scheduled_at, trigger, status)
                VALUES (?, ?, ?, ?, 'RING_NOW', ?)""",
                sessionId, elderId, checkDate, scheduledAt.atOffset(ZoneOffset.UTC), status.name());
        return sessionId;
    }

    private void insertQuestion(UUID sessionId, int no, Category category, String text, String audioKey) {
        jdbc.update("""
                INSERT INTO session_questions (session_id, no, category, text, source, audio_key)
                VALUES (?, ?, ?, ?, 'LLM', ?)""",
                sessionId, no, category.name(), text, audioKey);
    }

    private void insertAnswer(UUID sessionId, int questionNo, int attempt, NextAction next) {
        jdbc.update("""
                INSERT INTO answers (session_id, question_no, attempt, recording_key, transcript, answer, risk, next, created_at)
                VALUES (?, ?, ?, 'recording', '', 'POSITIVE', false, ?, ?)""",
                sessionId, questionNo, attempt, next.name(), NOW.atOffset(ZoneOffset.UTC));
    }

    private static byte[] stored(String name) throws Exception {
        return new ClassPathResource("system-audio/" + name + ".mp3").getContentAsByteArray();
    }

    private static String base64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    private String sessionStatus(UUID sessionId) {
        return jdbc.queryForObject("SELECT status FROM sessions WHERE id = ?", String.class, sessionId);
    }

    private ResultActions submitAnswer(String token, UUID sessionId, int questionNo, int attempt,
                                       MockMultipartFile audio) throws Exception {
        return mvc.perform(multipart("/elder/sessions/" + sessionId + "/answers")
                .file(audio)
                .param("questionNo", String.valueOf(questionNo))
                .param("attempt", String.valueOf(attempt))
                .header("Authorization", "Bearer " + token));
    }

    private ResultActions withToken(MockHttpServletRequestBuilder req, String token) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token));
    }

    private static MockMultipartFile sampleAudio() {
        return new MockMultipartFile("audio", "answer.webm", "audio/webm",
                "fake-webm-audio".getBytes(StandardCharsets.UTF_8));
    }
}
