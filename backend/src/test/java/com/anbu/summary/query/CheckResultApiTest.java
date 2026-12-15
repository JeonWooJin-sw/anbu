package com.anbu.summary.query;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** 03-spec §8.2 안부 결과 조회. 대화 기록은 dialog.api 연결 전이라 가짜 기록으로 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, CheckResultApiTest.FakeRecordsConfig.class})
class CheckResultApiTest {

    static class FakeRecords implements CheckRecords {
        final Map<String, Session> sessions = new ConcurrentHashMap<>();
        @Override public Optional<Session> lastSessionOn(UUID elderId, LocalDate date) {
            return Optional.ofNullable(sessions.get(elderId + "/" + date));
        }
        @Override public Optional<String> temporaryAudioUrl(String audioKey, Duration validFor) {
            return Optional.empty();
        }
    }

    @TestConfiguration
    static class FakeRecordsConfig {
        @Bean @Primary FakeRecords fakeRecords() { return new FakeRecords(); }
    }

    private static final LocalDate DAY = LocalDate.of(2026, 11, 12);

    @Autowired MockMvc mvc;
    @Autowired FakeRecords records;

    @Test
    void 그날_세션이_있으면_질문별_대답과_판정을_준다() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);
        records.sessions.put(elderId + "/" + DAY, new CheckRecords.Session(UUID.randomUUID(),
                SessionStatus.COMPLETED, SessionResult.CAUTION,
                Instant.parse("2026-11-12T00:01:12Z"), Instant.parse("2026-11-12T00:04:51Z"), null, null,
                List.of(
                        new CheckRecords.Answer(3, Category.PAIN, "오늘 아프거나 불편한 곳은 없으세요?", "무릎이 좀 아파",
                                QuestionResult.CAUTION, null, null, null),
                        new CheckRecords.Answer(5, Category.MOOD, "오늘 기분은 좀 어떠세요?", "그냥 그래요",
                                QuestionResult.UNCONFIRMED, UnconfirmedReason.AMBIGUOUS, null, null),
                        new CheckRecords.Answer(6, Category.SLEEP, "어젯밤 잘 주무셨어요?", "",
                                QuestionResult.UNCONFIRMED, UnconfirmedReason.UNRECOGNIZED, null, null))));

        call(get("/guardian/elders/" + elderId + "/checks?date=2026-11-12"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-11-12"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.result").value("CAUTION"))
                .andExpect(jsonPath("$.startedAt").value("2026-11-12T00:01:12Z"))
                .andExpect(jsonPath("$.durationSec").value(219))
                .andExpect(jsonPath("$.oneLine").isEmpty())          // 요약은 BE-A 요약 생성 뒤
                .andExpect(jsonPath("$.summary").isEmpty())
                .andExpect(jsonPath("$.answers[0].category").value("PAIN"))
                .andExpect(jsonPath("$.answers[0].question").value("오늘 아프거나 불편한 곳은 없으세요?"))
                .andExpect(jsonPath("$.answers[0].answer").value("무릎이 좀 아파"))
                .andExpect(jsonPath("$.answers[0].result").value("CAUTION"))
                .andExpect(jsonPath("$.answers[0].unconfirmedReason").isEmpty())
                .andExpect(jsonPath("$.answers[0].audioUrl").isEmpty())
                .andExpect(jsonPath("$.answers[1].result").value("UNCONFIRMED"))
                .andExpect(jsonPath("$.answers[1].unconfirmedReason").value("AMBIGUOUS"))
                .andExpect(jsonPath("$.answers[2].result").value("UNCONFIRMED"))
                .andExpect(jsonPath("$.answers[2].unconfirmedReason").value("UNRECOGNIZED"));
    }

    @Test
    void 그날_세션이_없으면_WAITING과_빈_목록() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);
        call(get("/guardian/elders/" + elderId + "/checks?date=2026-11-13"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.result").isEmpty())
                .andExpect(jsonPath("$.startedAt").isEmpty())
                .andExpect(jsonPath("$.durationSec").isEmpty())
                .andExpect(jsonPath("$.answers.length()").value(0));
    }

    @Test
    void 남의_고령자는_404_토큰이_없으면_401() throws Exception {
        UUID elderId = registerElder(newGuardianToken());
        call(get("/guardian/elders/" + elderId + "/checks?date=2026-11-12"), newGuardianToken())
                .andExpect(status().isNotFound());
        mvc.perform(get("/guardian/elders/" + elderId + "/checks?date=2026-11-12"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 날짜_형식이_틀리면_400() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);
        call(get("/guardian/elders/" + elderId + "/checks?date=2026-13-40"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        call(get("/guardian/elders/" + elderId + "/checks"), token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details.fields.date").value("required"));
    }

    // ---- 도우미: 실제 가입 · 로그인 · 등록 API로 준비한다 ----

    private String newGuardianToken() throws Exception {
        String email = "g-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/guardian/signup").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"password1\",\"name\":\"보호자\"}".formatted(email)));
        return JsonPath.read(mvc.perform(post("/guardian/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"password1\"}".formatted(email)))
                .andReturn().getResponse().getContentAsString(), "$.accessToken");
    }

    private UUID registerElder(String token) throws Exception {
        String res = call(post("/guardian/elders").contentType(MediaType.APPLICATION_JSON).content("""
                {"name": "이고령", "guardianPhone": "010-0000-0000", "diseases": ["HYPERTENSION"], "consent": true}
                """), token).andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(res, "$.elderId"));
    }

    private ResultActions call(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req,
                               String token) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token));
    }
}
