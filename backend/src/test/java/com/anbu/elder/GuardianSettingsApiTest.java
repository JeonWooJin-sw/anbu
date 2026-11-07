package com.anbu.elder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import com.anbu.guardian.Guardian;
import com.anbu.guardian.GuardianRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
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

/** 보호자 설정 저장(G05 · G06)을 실제 PostgreSQL에서 확인한다. */
@SpringBootTest(properties = "anbu.dev.test-guardian.enabled=true")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GuardianSettingsApiTest {

    @Autowired MockMvc mvc;
    @Autowired ElderRepository elders;
    @Autowired ElderMemberRepository members;
    @Autowired GuardianRepository guardians;

    private static final String FULL_ELDER = """
            {"basic": {"displayName": "김순자", "birthYear": 1945, "relationship": "어머니",
                       "guardianContact": "010-1234-5678", "lifeMemo": "혼자 사심"},
             "conditions": [{"conditionId": "HYPERTENSION"}, {"conditionId": "OTHER", "memo": "무릎 관절염"}],
             "medications": [{"name": "혈압약", "doseTimes": ["20:00", "08:00"]}],
             "checkTimes": ["09:00"]}
            """;

    // ---- 어르신 등록 · 수정 (G05) ----

    @Test
    void 등록하면_모든_묶음이_저장되고_다시_불러올_수_있다() throws Exception {
        String created = call(post("/elders").content(FULL_ELDER)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.id");
        Number createdVersion = JsonPath.read(created, "$.version");

        call(get("/elders/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(createdVersion.longValue())) // 생성 응답의 version으로 바로 수정할 수 있다
                .andExpect(jsonPath("$.basic.displayName").value("김순자"))
                .andExpect(jsonPath("$.status").value("SETUP"))
                .andExpect(jsonPath("$.timezone").value("Asia/Seoul"))
                .andExpect(jsonPath("$.conditions.length()").value(2))
                .andExpect(jsonPath("$.conditions[0].memo").doesNotExist())
                .andExpect(jsonPath("$.conditions[1].memo").value("무릎 관절염"))
                .andExpect(jsonPath("$.medications[0].doseTimes[0]").value("08:00")) // 시각순 정렬
                .andExpect(jsonPath("$.checkTimes[0]").value("09:00"));

        call(get("/elders")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == '" + id + "')].displayName").value("김순자"));
    }

    @Test
    void 수정은_보낸_묶음만_바꾸고_버전이_다르면_409() throws Exception {
        String id = createElder(FULL_ELDER);

        call(patch("/elders/" + id).content("""
                {"version": 99, "conditions": []}""")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("VERSION_CONFLICT"));

        long v = version(id);
        call(patch("/elders/" + id).content("""
                {"version": %d, "conditions": [{"conditionId": "DIABETES"}], "checkTimes": ["21:00", "09:00"]}"""
                .formatted(v)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(v + 1))
                .andExpect(jsonPath("$.conditions.length()").value(1))
                .andExpect(jsonPath("$.checkTimes[0]").value("09:00"))
                .andExpect(jsonPath("$.medications.length()").value(1))       // 안 보낸 묶음은 그대로
                .andExpect(jsonPath("$.basic.displayName").value("김순자"));
    }

    @Test
    void 잘못된_입력은_400_또는_422() throws Exception {
        call(post("/elders").content("""
                {"basic": {"displayName": " "}}""")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.requestId").exists());

        call(post("/elders").content("""
                {"basic": {"displayName": "김"}, "conditions": [{"conditionId": "DIABETES"}, {"conditionId": "DIABETES"}]}"""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("ELDER_INVALID"));

        call(post("/elders").content("""
                {"basic": {"displayName": "김"}, "conditions": [{"conditionId": "OTHER"}]}"""))
                .andExpect(status().isUnprocessableContent());

        call(post("/elders").content("""
                {"basic": {"displayName": "김"}, "checkTimes": ["09:00", "12:00", "18:00"]}"""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.details.field").value("checkTimes"));

        call(post("/elders").content("""
                {"basic": {"displayName": "김"}, "checkTimes": ["23:40", "00:10"]}"""))  // 자정을 넘겨 30분 차이
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void 다른_보호자의_어르신은_404() throws Exception {
        Guardian other = guardians.save(new Guardian(UUID.randomUUID(), UUID.randomUUID() + "@x.test", "남", Instant.now()));
        Elder elder = elders.save(Elder.create(UUID.randomUUID(), "남의 어르신", "Asia/Seoul", Instant.now()));
        members.save(ElderMember.owner(elder.getId(), other.getId(), Instant.now()));

        call(get("/elders/" + elder.getId())).andExpect(status().isNotFound());
        call(patch("/elders/" + elder.getId()).content("""
                {"version": 0, "conditions": []}""")).andExpect(status().isNotFound());
        call(post("/elders/" + elder.getId() + "/consents").content("""
                {"type": "GUARDIAN_NOTICE", "documentVersion": "v1"}""")).andExpect(status().isNotFound());
    }

    // ---- 동의 (G-03 · G-06) ----

    @Test
    void 동의는_종류별로_하나만_유지되고_철회하면_빠진다() throws Exception {
        String id = createElder(FULL_ELDER);
        String notice = """
                {"type": "GUARDIAN_NOTICE", "documentVersion": "%s"}""";

        call(post("/elders/" + id + "/consents").content(notice.formatted("v1"))).andExpect(status().isNoContent());
        call(post("/elders/" + id + "/consents").content(notice.formatted("v2"))).andExpect(status().isNoContent());
        call(get("/elders/" + id)).andExpect(jsonPath("$.consents.length()").value(1))
                .andExpect(jsonPath("$.consents[0].documentVersion").value("v2"));

        call(delete("/elders/" + id + "/consents/GUARDIAN_NOTICE")).andExpect(status().isNoContent());
        call(get("/elders/" + id)).andExpect(jsonPath("$.consents.length()").value(0));
    }

    private long version(String elderId) throws Exception {
        Number v = JsonPath.read(call(get("/elders/" + elderId)).andReturn().getResponse().getContentAsString(), "$.version");
        return v.longValue();
    }

    private String createElder(String json) throws Exception {
        String body = call(post("/elders").content(json)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions call(MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON));
    }
}
