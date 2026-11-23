package com.anbu.schedule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 03-spec §4.2 즉시 안부 시작. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, RingNowApiTest.FixedClockConfig.class})
class RingNowApiTest {

    private static final Instant NOW = Instant.parse("2026-11-12T05:05:00.789Z");

    @TestConfiguration
    static class FixedClockConfig {
        @Bean @Primary Clock fixedClock() { return Clock.fixed(NOW, ZoneOffset.UTC); }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void 지금_시각으로_WAITING_세션을_연다() throws Exception {
        String token = newGuardianToken();
        UUID elderId = registerElder(token);

        String res = call(post("/guardian/elders/" + elderId + "/sessions/ring-now"), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.scheduledAt").value("2026-11-12T05:05:00Z"))
                .andReturn().getResponse().getContentAsString();

        UUID sessionId = UUID.fromString(JsonPath.read(res, "$.sessionId"));
        assertThat(jdbc.queryForObject("select elder_id from sessions where id = ?", UUID.class, sessionId))
                .isEqualTo(elderId);
        assertThat(jdbc.queryForObject("select trigger from sessions where id = ?", String.class, sessionId))
                .isEqualTo("RING_NOW");
    }

    @Test
    void 남의_고령자는_404_토큰이_없으면_401() throws Exception {
        UUID elderId = registerElder(newGuardianToken());
        call(post("/guardian/elders/" + elderId + "/sessions/ring-now"), newGuardianToken())
                .andExpect(status().isNotFound());
        mvc.perform(post("/guardian/elders/" + elderId + "/sessions/ring-now"))
                .andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("select count(*) from sessions where elder_id = ?", Integer.class, elderId))
                .isZero();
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

    private ResultActions call(MockHttpServletRequestBuilder req, String token) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token));
    }
}
