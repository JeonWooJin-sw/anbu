package com.anbu.account.elder;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import com.anbu.account.MovableClock;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.SessionTrigger;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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

/** 03-spec §3.2 고령자 목록 · 오늘 상태 조회 (`GET /api/guardian/elders`)를 실제 PostgreSQL에서 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MovableClock.Config.class})
class GuardianElderListApiTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    @Autowired MockMvc mvc;
    @Autowired MovableClock clock;
    @Autowired JdbcTemplate jdbc;

    @Test
    void 등록한_고령자가_없으면_빈_목록을_돌려준다() throws Exception {
        String token = tokenOfNewGuardian();

        call(get("/guardian/elders"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elders.length()").value(0));
    }

    @Test
    void 토큰이_없으면_401() throws Exception {
        mvc.perform(get("/guardian/elders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void 본인_고령자만_등록순으로_보이고_서울_오늘_마지막_세션과_설정_연결_상태를_반영한다() throws Exception {
        // UTC 날짜와 Asia/Seoul 날짜가 다른 시각(16:00Z = 다음 날 01:00 KST)으로 맞춘다
        Instant next16z = clock.instant().atZone(ZoneOffset.UTC).toLocalDate()
                .plusDays(1).atTime(16, 0).atZone(ZoneOffset.UTC).toInstant();
        clock.advance(Duration.between(clock.instant(), next16z));
        LocalDate utcDate = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        LocalDate seoulToday = LocalDate.ofInstant(clock.instant(), SEOUL);

        String myToken = tokenOfNewGuardian();
        String otherToken = tokenOfNewGuardian();

        RegisteredElder first = registerElder(myToken, "김어머니");
        clock.advance(Duration.ofSeconds(1));
        RegisteredElder second = registerElder(myToken, "이아버지");
        clock.advance(Duration.ofSeconds(1));
        registerElder(otherToken, "남의어르신");

        // 첫 번째 고령자: 설정 저장 + 기기 연결 완료
        call(put("/guardian/elders/" + first.id() + "/settings").content("""
                {"callTime": "09:00", "customQuestions": []}
                """), myToken).andExpect(status().isOk());
        mvc.perform(post("/elder/link").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"%s\"}".formatted(first.linkCode()))
                        .with(r -> { r.setRemoteAddr("10.0.1.1"); return r; }))
                .andExpect(status().isOk());

        // 첫 번째 고령자: 서울 어제(UTC 날짜) 세션과 서울 오늘 세션 2건 -> 오늘 마지막 세션(COMPLETED / CAUTION)을 쓴다
        insertSession(first.id(), utcDate, next16z.minus(Duration.ofHours(10)), SessionStatus.NO_ANSWER, null);
        insertSession(first.id(), seoulToday, next16z.minus(Duration.ofMinutes(30)), SessionStatus.WAITING, null);
        UUID completed = insertSession(first.id(), seoulToday, next16z, SessionStatus.COMPLETED,
                SessionResult.CAUTION);
        insertSummary(completed, "무릎 통증 외에는 평소와 비슷하세요");

        // 두 번째 고령자: 서울 어제(UTC 날짜) 세션만 있고 오늘은 없음 -> WAITING / null
        insertSession(second.id(), utcDate, next16z.minus(Duration.ofHours(10)), SessionStatus.COMPLETED,
                SessionResult.NORMAL);

        call(get("/guardian/elders"), myToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elders.length()").value(2))
                .andExpect(jsonPath("$.elders[0].elderId").value(first.id().toString()))
                .andExpect(jsonPath("$.elders[0].name").value("김어머니"))
                .andExpect(jsonPath("$.elders[0].linked").value(true))
                .andExpect(jsonPath("$.elders[0].callTime").value("09:00"))
                .andExpect(jsonPath("$.elders[0].todayStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.elders[0].todayResult").value("CAUTION"))
                .andExpect(jsonPath("$.elders[0].todayOneLine").value("무릎 통증 외에는 평소와 비슷하세요"))
                .andExpect(jsonPath("$.elders[1].elderId").value(second.id().toString()))
                .andExpect(jsonPath("$.elders[1].name").value("이아버지"))
                .andExpect(jsonPath("$.elders[1].linked").value(false))
                .andExpect(jsonPath("$.elders[1].callTime").value(nullValue()))
                .andExpect(jsonPath("$.elders[1].todayStatus").value("WAITING"))
                .andExpect(jsonPath("$.elders[1].todayResult").value(nullValue()))
                .andExpect(jsonPath("$.elders[1].todayOneLine").value(nullValue()));
    }

    @Test
    void 오늘_세션의_판정이_아직_없으면_todayResult는_null() throws Exception {
        LocalDate seoulToday = LocalDate.ofInstant(clock.instant(), SEOUL);
        String token = tokenOfNewGuardian();
        RegisteredElder elder = registerElder(token, "박어르신");

        insertSession(elder.id(), seoulToday, clock.instant(), SessionStatus.IN_PROGRESS, null);

        call(get("/guardian/elders"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elders[0].todayStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.elders[0].todayResult").value(nullValue()))
                .andExpect(jsonPath("$.elders[0].todayOneLine").value(nullValue()));
    }

    @Test
    void 오늘_세션이_끝났어도_요약이_아직_없으면_todayOneLine은_null() throws Exception {
        LocalDate seoulToday = LocalDate.ofInstant(clock.instant(), SEOUL);
        String token = tokenOfNewGuardian();
        RegisteredElder elder = registerElder(token, "최어르신");

        insertSession(elder.id(), seoulToday, clock.instant(), SessionStatus.COMPLETED, SessionResult.NORMAL);

        call(get("/guardian/elders"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elders[0].todayStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.elders[0].todayOneLine").value(nullValue()));
    }

    private UUID insertSession(UUID elderId, LocalDate checkDate, Instant scheduledAt,
                               SessionStatus status, SessionResult result) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO sessions (id, elder_id, check_date, scheduled_at, trigger, status, result)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                id, elderId, checkDate, scheduledAt.atOffset(ZoneOffset.UTC),
                SessionTrigger.SCHEDULED.name(), status.name(), result == null ? null : result.name());
        return id;
    }

    private void insertSummary(UUID sessionId, String oneLine) {
        jdbc.update("INSERT INTO summaries (session_id, one_line, summary, created_at) VALUES (?, ?, ?, ?)",
                sessionId, oneLine, "요약", clock.instant().atOffset(ZoneOffset.UTC));
    }

    private String tokenOfNewGuardian() throws Exception {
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

    private RegisteredElder registerElder(String token, String name) throws Exception {
        String res = call(post("/guardian/elders").content("""
                {"name": "%s", "guardianPhone": "010-0000-0000", "diseases": ["HYPERTENSION"], "consent": true}
                """.formatted(name)), token)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return new RegisteredElder(UUID.fromString(JsonPath.read(res, "$.elderId")), JsonPath.read(res, "$.linkCode"));
    }

    private ResultActions call(MockHttpServletRequestBuilder req, String token) throws Exception {
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + token));
    }

    private record RegisteredElder(UUID id, String linkCode) {}
}
