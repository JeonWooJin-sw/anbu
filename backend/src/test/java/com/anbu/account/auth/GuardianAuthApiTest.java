package com.anbu.account.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import com.anbu.account.MovableClock;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 03-spec §3.2 회원가입 · 로그인, §1.1 accessToken 7일. 테스트 보호자는 꺼진 기본 설정으로 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MovableClock.Config.class})
class GuardianAuthApiTest {

    private static final String ELDER = """
            {"name": "이고령", "guardianPhone": "010-0000-0000", "diseases": ["HYPERTENSION"], "consent": true}
            """;

    @Autowired MockMvc mvc;
    @Autowired MovableClock clock;

    @Test
    void 가입하고_로그인한_토큰으로_고령자를_등록하고_조회한다() throws Exception {
        String email = uniqueEmail();
        String guardianId = JsonPath.read(signUp(email, "password1", "김보호")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.guardianId");

        String login = login(email.toUpperCase(), "password1")       // 이메일 대소문자 무시
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardianId").value(guardianId))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(login, "$.accessToken");

        String elderId = JsonPath.read(call(post("/guardian/elders").content(ELDER), token)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.elderId");
        call(get("/guardian/elders/" + elderId + "/settings"), token).andExpect(status().isOk());
    }

    @Test
    void 다른_보호자의_토큰으로는_내_고령자가_404() throws Exception {
        String mine = tokenOfNewGuardian();
        String theirs = tokenOfNewGuardian();
        String elderId = JsonPath.read(call(post("/guardian/elders").content(ELDER), mine)
                .andReturn().getResponse().getContentAsString(), "$.elderId");

        call(get("/guardian/elders/" + elderId + "/settings"), theirs).andExpect(status().isNotFound());
    }

    @Test
    void 이미_가입한_이메일은_400_email_칸() throws Exception {
        String email = uniqueEmail();
        signUp(email, "password1", "김보호").andExpect(status().isCreated());
        signUp(" " + email.toUpperCase() + " ", "password2", "박보호")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details.fields.email").exists());
    }

    @Test
    void 가입_입력값이_틀리면_400() throws Exception {
        signUp("not-an-email", "password1", "김보호").andExpect(status().isBadRequest());
        signUp(uniqueEmail(), "short", "김보호").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details.fields.password").exists());
        signUp(uniqueEmail(), "password1", " ").andExpect(status().isBadRequest());
    }

    @Test
    void 비밀번호가_틀리거나_없는_이메일이면_똑같이_401() throws Exception {
        String email = uniqueEmail();
        signUp(email, "password1", "김보호");
        login(email, "wrong-password").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        login(uniqueEmail(), "password1").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void 토큰이_없거나_틀리거나_7일이_지나면_401() throws Exception {
        String token = tokenOfNewGuardian();
        call(post("/guardian/elders").content(ELDER), token).andExpect(status().isCreated());

        mvc.perform(post("/guardian/elders").contentType(MediaType.APPLICATION_JSON).content(ELDER))
                .andExpect(status().isUnauthorized());
        call(post("/guardian/elders").content(ELDER), "wrong-token").andExpect(status().isUnauthorized());
        mvc.perform(post("/guardian/elders").contentType(MediaType.APPLICATION_JSON).content(ELDER)
                        .header("Authorization", "Basic " + token))
                .andExpect(status().isUnauthorized());

        clock.advance(Duration.ofDays(7));
        call(post("/guardian/elders").content(ELDER), token).andExpect(status().isUnauthorized());
    }

    private String tokenOfNewGuardian() throws Exception {
        String email = uniqueEmail();
        signUp(email, "password1", "보호자");
        return JsonPath.read(login(email, "password1").andReturn().getResponse().getContentAsString(), "$.accessToken");
    }

    private ResultActions signUp(String email, String password, String name) throws Exception {
        return mvc.perform(post("/guardian/signup").contentType(MediaType.APPLICATION_JSON).content(
                "{\"email\": \"%s\", \"password\": \"%s\", \"name\": \"%s\"}".formatted(email, password, name)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/guardian/login").contentType(MediaType.APPLICATION_JSON).content(
                "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password)));
    }

    private ResultActions call(MockHttpServletRequestBuilder req, String token) throws Exception {
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + token));
    }

    private static String uniqueEmail() {
        return "g-" + UUID.randomUUID() + "@example.com";
    }
}
