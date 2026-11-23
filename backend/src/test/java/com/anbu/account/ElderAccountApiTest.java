package com.anbu.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import com.anbu.account.api.AccountApi;
import com.anbu.common.ApiException;
import com.anbu.common.contract.Disease;
import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 03-spec §3.2 고령자 등록 · 안부 설정 · 기기 연결을 실제 PostgreSQL에서 확인한다. 경로 앞 /api(context-path)는 MockMvc에서 빠진다. */
@SpringBootTest(properties = "anbu.dev.test-guardian.enabled=true")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ElderAccountApiTest.ClockConfig.class})
class ElderAccountApiTest {

    /** 연결 번호 만료를 시험하려고 시각을 앞으로 돌릴 수 있는 Clock. */
    static class MovableClock extends Clock {
        private volatile Instant now = Instant.parse("2026-11-19T00:00:00Z");
        void advance(Duration d) { now = now.plus(d); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @TestConfiguration
    static class ClockConfig {
        @Bean @Primary MovableClock movableClock() { return new MovableClock(); }
    }

    private static final String REGISTER = """
            {"name": "이고령", "guardianPhone": "010-0000-0000", "diseases": ["HYPERTENSION"], "consent": true}
            """;

    @Autowired MockMvc mvc;
    @Autowired MovableClock clock;
    @Autowired ElderRepository elders;
    @Autowired GuardianRepository guardians;
    @Autowired AccountApi accountApi;

    // ---- 고령자 등록 · 설정 ----

    @Test
    void 등록하면_연결_번호가_나오고_설정_조회에_그대로_보인다() throws Exception {
        String res = call(post("/guardian/elders").content(REGISTER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.linkCode").value(org.hamcrest.Matchers.matchesPattern("^[0-9]{6}$")))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(res, "$.elderId");
        String code = JsonPath.read(res, "$.linkCode");

        call(get("/guardian/elders/" + id + "/settings")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("이고령"))
                .andExpect(jsonPath("$.guardianPhone").value("010-0000-0000"))
                .andExpect(jsonPath("$.diseases[0]").value("HYPERTENSION"))
                .andExpect(jsonPath("$.medications.length()").value(0))
                .andExpect(jsonPath("$.callTime").isEmpty())          // 설정 저장 전 (Q-28)
                .andExpect(jsonPath("$.customQuestions.length()").value(0))
                .andExpect(jsonPath("$.totalQuestions").value(7))     // 기본 6 + 질병 1
                .andExpect(jsonPath("$.linked").value(false))
                .andExpect(jsonPath("$.linkCode").value(code));
    }

    @Test
    void 동의가_없거나_지병이_없으면_등록되지_않는다() throws Exception {
        call(post("/guardian/elders").content(REGISTER.replace("true", "false")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details.fields.consent").exists());
        call(post("/guardian/elders").content(REGISTER.replace("[\"HYPERTENSION\"]", "[]")))
                .andExpect(status().isBadRequest());
        call(post("/guardian/elders").content(REGISTER.replace("HYPERTENSION", "CANCER")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 설정을_저장하면_질문_수가_바뀌고_보내지_않은_항목은_그대로다() throws Exception {
        String id = register();
        call(put("/guardian/elders/" + id + "/settings").content("""
                {"callTime": "09:00", "medications": [" 혈압약 "],
                 "customQuestions": ["산책은 다녀오셨어요?"]}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.callTime").value("09:00"))
                .andExpect(jsonPath("$.totalQuestions").value(8));

        call(get("/guardian/elders/" + id + "/settings"))
                .andExpect(jsonPath("$.callTime").value("09:00"))
                .andExpect(jsonPath("$.diseases[0]").value("HYPERTENSION"))   // 안 보냈으니 그대로
                .andExpect(jsonPath("$.guardianPhone").value("010-0000-0000"))
                .andExpect(jsonPath("$.medications[0]").value("혈압약"))
                .andExpect(jsonPath("$.customQuestions[0]").value("산책은 다녀오셨어요?"));

        call(put("/guardian/elders/" + id + "/settings").content("""
                {"callTime": "20:30", "diseases": ["DIABETES", "ARTHRITIS", "DIABETES"], "customQuestions": []}
                """))
                .andExpect(jsonPath("$.totalQuestions").value(8));            // 6 + 질병 2 (중복 제거)
    }

    @Test
    void 설정_입력값이_명세를_벗어나면_400() throws Exception {
        String id = register();
        String url = "/guardian/elders/" + id + "/settings";
        call(put(url).content("{\"callTime\": \"9:00\", \"customQuestions\": []}")).andExpect(status().isBadRequest());
        call(put(url).content("{\"callTime\": \"09:00\", \"customQuestions\": [\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"]}"))
                .andExpect(status().isBadRequest());
        call(put(url).content("{\"callTime\": \"09:00\", \"diseases\": [], \"customQuestions\": []}"))
                .andExpect(status().isBadRequest());
        call(put(url).content("{\"callTime\": \"09:00\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void 다른_보호자의_고령자는_없는_것처럼_404() throws Exception {
        Guardian other = guardians.save(new Guardian(UUID.randomUUID(), UUID.randomUUID() + "@x.test", "남", clock.instant()));
        Elder theirs = Elder.register(UUID.randomUUID(), other.getId(), "남의 고령자", "010-1111-1111",
                List.of(Disease.DIABETES), clock.instant());
        elders.save(theirs);

        call(get("/guardian/elders/" + theirs.getId() + "/settings"))
                .andExpect(status().isNotFound());
        call(put("/guardian/elders/" + theirs.getId() + "/settings")
                .content("{\"callTime\": \"09:00\", \"customQuestions\": []}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void elderId가_UUID가_아니면_400() throws Exception {
        call(get("/guardian/elders/not-a-uuid/settings"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details.fields.elderId").exists());
    }

    @Test
    void 깨진_JSON은_400() throws Exception {
        call(post("/guardian/elders").content("{\"name\": ")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    // ---- 기기 연결 ----

    @Test
    void 연결하면_토큰이_나오고_번호는_폐기되며_토큰으로_고령자를_찾는다() throws Exception {
        String res = call(post("/guardian/elders").content(REGISTER)).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(res, "$.elderId");
        String code = JsonPath.read(res, "$.linkCode");

        String linked = link(code, "10.0.0.1").andExpect(status().isOk())
                .andExpect(jsonPath("$.elderId").value(id))
                .andExpect(jsonPath("$.guardianPhone").value("010-0000-0000"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(linked, "$.deviceToken");

        link(code, "10.0.0.1").andExpect(status().isNotFound())               // 1회용
                .andExpect(jsonPath("$.error.code").value("LINK_CODE_INVALID"));
        call(get("/guardian/elders/" + id + "/settings"))
                .andExpect(jsonPath("$.linked").value(true))
                .andExpect(jsonPath("$.linkCode").isEmpty());

        assertThat(accountApi.resolveElder(token).toString()).isEqualTo(id);
        assertThat(accountApi.getElderSettings(UUID.fromString(id)).diseases()).containsExactly(Disease.HYPERTENSION);
        assertThatThrownBy(() -> accountApi.resolveElder("wrong")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> accountApi.resolveElder("")).isInstanceOf(ApiException.class);
    }

    @Test
    void 번호는_10분이_지나면_못_쓰고_설정_조회에서_새_번호가_나온다() throws Exception {
        String res = call(post("/guardian/elders").content(REGISTER)).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(res, "$.elderId");
        String oldCode = JsonPath.read(res, "$.linkCode");

        clock.advance(Duration.ofMinutes(10));
        link(oldCode, "10.0.0.2").andExpect(status().isNotFound());

        String settings = call(get("/guardian/elders/" + id + "/settings")).andReturn().getResponse().getContentAsString();
        String newCode = JsonPath.read(settings, "$.linkCode");
        assertThat(newCode).matches("^[0-9]{6}$");
        link(newCode, "10.0.0.2").andExpect(status().isOk());
    }

    @Test
    void 같은_IP에서_5번_틀리면_맞는_번호도_429() throws Exception {
        String code = JsonPath.read(call(post("/guardian/elders").content(REGISTER))
                .andReturn().getResponse().getContentAsString(), "$.linkCode");
        String wrong = code.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) link(wrong, "10.0.0.3").andExpect(status().isNotFound());

        link(code, "10.0.0.3").andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("TOO_MANY_ATTEMPTS"));
        link(code, "10.0.0.4").andExpect(status().isOk());                    // 다른 IP는 영향 없음
    }

    private String register() throws Exception {
        return JsonPath.read(call(post("/guardian/elders").content(REGISTER))
                .andReturn().getResponse().getContentAsString(), "$.elderId");
    }

    private ResultActions link(String code, String ip) throws Exception {
        return call(post("/elder/link").content("{\"code\": \"" + code + "\"}")
                .with(r -> { r.setRemoteAddr(ip); return r; }));
    }

    private ResultActions call(MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON));
    }
}
