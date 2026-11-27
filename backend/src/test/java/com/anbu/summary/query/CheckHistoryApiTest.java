package com.anbu.summary.query;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import com.anbu.common.contract.NotificationType;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.SessionTrigger;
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

/** 03-spec §8.2 기간별 안부 이력 조회를 실제 PostgreSQL의 대화 · 요약 · 알림 기록으로 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CheckHistoryApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void 기간_안_날짜별_마지막_세션의_상태_판정_한줄_알림여부를_날짜_오름차순으로_준다() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);

        // 11-10: 완료 + 요약 + 알림
        UUID day10 = insertSession(elderId, "2026-11-10", "2026-11-10T00:00:00Z", SessionStatus.COMPLETED,
                SessionResult.CAUTION);
        insertSummary(day10, "무릎 통증 외에는 평소와 비슷하세요");
        insertNotification(day10, elderId, NotificationType.CAUTION);

        // 11-11: 세션 없음 -> 목록에 없다

        // 11-12: 앞 세션(미응답, 알림 있음)과 마지막 세션(완료, 요약·알림 없음) -> 마지막 세션 기준
        UUID early = insertSession(elderId, "2026-11-12", "2026-11-12T00:00:00Z", SessionStatus.NO_ANSWER, null);
        insertNotification(early, elderId, NotificationType.NO_ANSWER);
        insertSession(elderId, "2026-11-12", "2026-11-12T03:00:00Z", SessionStatus.COMPLETED, SessionResult.NORMAL);

        // 기간 밖(11-13)은 없다
        insertSession(elderId, "2026-11-13", "2026-11-13T00:00:00Z", SessionStatus.COMPLETED, SessionResult.NORMAL);

        call(get("/guardian/elders/" + elderId + "/checks/history?from=2026-11-10&to=2026-11-12"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].date").value("2026-11-10"))
                .andExpect(jsonPath("$.items[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.items[0].result").value("CAUTION"))
                .andExpect(jsonPath("$.items[0].oneLine").value("무릎 통증 외에는 평소와 비슷하세요"))
                .andExpect(jsonPath("$.items[0].alertSent").value(true))
                .andExpect(jsonPath("$.items[1].date").value("2026-11-12"))
                .andExpect(jsonPath("$.items[1].status").value("COMPLETED"))
                .andExpect(jsonPath("$.items[1].result").value("NORMAL"))
                .andExpect(jsonPath("$.items[1].oneLine").value(nullValue()))
                .andExpect(jsonPath("$.items[1].alertSent").value(false));
    }

    @Test
    void 기간_안에_세션이_없으면_빈_목록() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);

        call(get("/guardian/elders/" + elderId + "/checks/history?from=2026-11-01&to=2026-11-07"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void 시작일이_종료일보다_늦으면_400() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);

        call(get("/guardian/elders/" + elderId + "/checks/history?from=2026-11-12&to=2026-11-10"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void 남의_고령자는_404_토큰이_없으면_401() throws Exception {
        UUID elderId = registerElder(newGuardianToken());

        call(get("/guardian/elders/" + elderId + "/checks/history?from=2026-11-10&to=2026-11-12"),
                newGuardianToken()).andExpect(status().isNotFound());
        mvc.perform(get("/guardian/elders/" + elderId + "/checks/history?from=2026-11-10&to=2026-11-12"))
                .andExpect(status().isUnauthorized());
    }

    private UUID insertSession(UUID elderId, String checkDate, String scheduledAt, SessionStatus status,
                               SessionResult result) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO sessions (id, elder_id, check_date, scheduled_at, trigger, status, result)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                id, elderId, LocalDate.parse(checkDate), Instant.parse(scheduledAt).atOffset(ZoneOffset.UTC),
                SessionTrigger.SCHEDULED.name(), status.name(), result == null ? null : result.name());
        return id;
    }

    private void insertSummary(UUID sessionId, String oneLine) {
        jdbc.update("INSERT INTO summaries (session_id, one_line, summary, created_at) VALUES (?, ?, ?, ?)",
                sessionId, oneLine, "요약", Instant.now().atOffset(ZoneOffset.UTC));
    }

    private void insertNotification(UUID sessionId, UUID elderId, NotificationType type) {
        jdbc.update("""
                INSERT INTO notifications (id, session_id, elder_id, type, rule, category, message, sent_at)
                VALUES (?, ?, ?, ?, ?, NULL, ?, ?)""",
                UUID.randomUUID(), sessionId, elderId, type.name(), "R-10", "알림", Instant.now().atOffset(ZoneOffset.UTC));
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
