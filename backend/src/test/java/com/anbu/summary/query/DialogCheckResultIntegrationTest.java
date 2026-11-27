package com.anbu.summary.query;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.SessionTrigger;
import com.anbu.question.api.QuestionSource;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 03-spec §8.2 안부 결과 조회가 실제 DialogCheckRecords -> DialogApi로 DB 대화 테이블을 읽는지 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DialogCheckResultIntegrationTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 20);

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void 실제_대화_테이블에서_그날_마지막_세션의_대답과_판정을_읽는다() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);

        // 같은 날 이전 세션(NO_ANSWER)보다 마지막 세션(COMPLETED)을 돌려줘야 한다
        insertSession(elderId, DAY, Instant.parse("2026-11-20T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.NO_ANSWER, null, null, null);

        Instant startedAt = Instant.parse("2026-11-20T00:01:12Z");
        Instant endedAt = Instant.parse("2026-11-20T00:04:51Z");
        UUID latest = insertSession(elderId, DAY, Instant.parse("2026-11-20T00:01:00Z"),
                SessionTrigger.RING_NOW, SessionStatus.COMPLETED, SessionResult.CAUTION, startedAt, endedAt);

        insertQuestion(latest, 2, Category.MEAL, "아침은 드셨어요?", QuestionResult.NORMAL);
        insertQuestion(latest, 1, Category.PAIN, "오늘 아프거나 불편한 곳이 있으세요?", QuestionResult.CAUTION);
        insertQuestion(latest, 3, Category.SLEEP, "어젯밤 잘 주무셨어요?", null);

        insertAnswer(elderId, latest, 1, 1, "음...", AnswerClassification.UNCONFIRMED, startedAt.plusSeconds(15));
        insertAnswer(elderId, latest, 1, 2, "무릎이 좀 아파", AnswerClassification.NEGATIVE, startedAt.plusSeconds(40));
        insertAnswer(elderId, latest, 2, 1, "죽을 먹었어요", AnswerClassification.POSITIVE, startedAt.plusSeconds(80));

        call(get("/guardian/elders/" + elderId + "/checks?date=2026-11-20"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-11-20"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.result").value("CAUTION"))
                .andExpect(jsonPath("$.startedAt").value("2026-11-20T00:01:12Z"))
                .andExpect(jsonPath("$.durationSec").value(219))
                .andExpect(jsonPath("$.oneLine").value(nullValue()))
                .andExpect(jsonPath("$.summary").value(nullValue()))
                .andExpect(jsonPath("$.answers.length()").value(2))
                .andExpect(jsonPath("$.answers[0].category").value("PAIN"))
                .andExpect(jsonPath("$.answers[0].question").value("오늘 아프거나 불편한 곳이 있으세요?"))
                .andExpect(jsonPath("$.answers[0].answer").value("무릎이 좀 아파"))
                .andExpect(jsonPath("$.answers[0].result").value("CAUTION"))
                .andExpect(jsonPath("$.answers[0].audioUrl").value(nullValue()))
                .andExpect(jsonPath("$.answers[1].category").value("MEAL"))
                .andExpect(jsonPath("$.answers[1].question").value("아침은 드셨어요?"))
                .andExpect(jsonPath("$.answers[1].answer").value("죽을 먹었어요"))
                .andExpect(jsonPath("$.answers[1].result").value("NORMAL"))
                .andExpect(jsonPath("$.answers[1].audioUrl").value(nullValue()));
    }

    @Test
    void 통화_중이면_대답은_돌려주고_질문별_판정은_null이다() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);

        Instant startedAt = Instant.parse("2026-11-20T00:01:12Z");
        UUID session = insertSession(elderId, DAY, Instant.parse("2026-11-20T00:00:00Z"),
                SessionTrigger.SCHEDULED, SessionStatus.IN_PROGRESS, null, startedAt, null);
        insertQuestion(session, 1, Category.SLEEP, "어젯밤 잘 주무셨어요?", null);
        insertQuestion(session, 2, Category.MEAL, "아침은 드셨어요?", null);
        insertAnswer(elderId, session, 1, 1, "잘 잤어요", AnswerClassification.POSITIVE, startedAt.plusSeconds(15));

        call(get("/guardian/elders/" + elderId + "/checks?date=2026-11-20"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.result").value(nullValue()))
                .andExpect(jsonPath("$.answers.length()").value(1))
                .andExpect(jsonPath("$.answers[0].category").value("SLEEP"))
                .andExpect(jsonPath("$.answers[0].answer").value("잘 잤어요"))
                .andExpect(jsonPath("$.answers[0].result").value(nullValue()));
    }

    @Test
    void 그날_세션이_없으면_WAITING과_빈_목록을_돌려준다() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);

        call(get("/guardian/elders/" + elderId + "/checks?date=2026-11-21"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-11-21"))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.result").value(nullValue()))
                .andExpect(jsonPath("$.startedAt").value(nullValue()))
                .andExpect(jsonPath("$.durationSec").value(nullValue()))
                .andExpect(jsonPath("$.oneLine").value(nullValue()))
                .andExpect(jsonPath("$.summary").value(nullValue()))
                .andExpect(jsonPath("$.answers.length()").value(0));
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

    private void insertQuestion(UUID sessionId, int no, Category category, String text, QuestionResult result) {
        jdbc.update("""
                INSERT INTO session_questions (session_id, no, category, text, source, result)
                VALUES (?, ?, ?, ?, ?, ?)""",
                sessionId, no, category.name(), text, QuestionSource.LLM.name(),
                result == null ? null : result.name());
    }

    private void insertAnswer(UUID elderId, UUID sessionId, int questionNo, int attempt, String transcript,
                              AnswerClassification answer, Instant createdAt) {
        jdbc.update("""
                INSERT INTO answers (session_id, question_no, attempt, recording_key, transcript, answer, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                sessionId, questionNo, attempt,
                "recordings/" + elderId + "/" + sessionId + "/" + questionNo + "-" + attempt + ".webm",
                transcript, answer.name(), createdAt.atOffset(ZoneOffset.UTC));
    }

    private String newGuardianToken() throws Exception {
        String email = "g-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/guardian/signup").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"password1\",\"name\":\"보호자\"}".formatted(email)))
                .andExpect(status().isCreated());
        String res = mvc.perform(post("/guardian/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"password1\"}".formatted(email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(res, "$.accessToken");
    }

    private UUID registerElder(String token) throws Exception {
        String res = call(post("/guardian/elders").contentType(MediaType.APPLICATION_JSON).content("""
                {"name": "이고령", "guardianPhone": "010-0000-0000", "diseases": ["HYPERTENSION"], "consent": true}
                """), token)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(res, "$.elderId"));
    }

    private ResultActions call(MockHttpServletRequestBuilder req, String token) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token));
    }
}
