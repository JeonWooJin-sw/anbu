package com.anbu.elder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
                .andExpect(jsonPath("$.checkTimes[0]").value("09:00"))
                .andExpect(jsonPath("$.configNeedsValidation").value(true));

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
        call(get("/elders/" + elder.getId() + "/question-config")).andExpect(status().isNotFound());
        call(post("/elders/" + elder.getId() + "/fixed-questions").content("""
                {"text": "식사하셨어요?", "answerFrame": "YES_NO"}""")).andExpect(status().isNotFound());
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

    // ---- 고정 질문 (G06) ----

    @Test
    void 고정_질문은_수정하면_revision이_오르고_삭제하면_목록에서_빠진다() throws Exception {
        String id = createElder(FULL_ELDER);
        String qid = JsonPath.read(call(post("/elders/" + id + "/fixed-questions").content("""
                        {"text": "오늘 산책하셨어요?", "answerFrame": "YES_NO", "notifyOptionIds": ["NO"]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.revision").value(1))
                .andExpect(jsonPath("$.optionIds.length()").value(2))
                .andReturn().getResponse().getContentAsString(), "$.id");

        // 활성 상태만 바꾸면 revision은 그대로
        call(patch("/elders/" + id + "/fixed-questions/" + qid).content("""
                {"version": 0, "active": false}""")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE")).andExpect(jsonPath("$.revision").value(1));

        // 틀을 바꾸면 알림 보기는 초기화되고 revision이 오른다
        call(patch("/elders/" + id + "/fixed-questions/" + qid).content("""
                {"version": 1, "answerFrame": "FREE", "active": true}""")).andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(2))
                .andExpect(jsonPath("$.notifyOptionIds.length()").value(0));

        call(delete("/elders/" + id + "/fixed-questions/" + qid)).andExpect(status().isNoContent());
        call(get("/elders/" + id + "/fixed-questions")).andExpect(jsonPath("$.items.length()").value(0));
        call(delete("/elders/" + id + "/fixed-questions/" + qid)).andExpect(status().isNotFound());
    }

    @Test
    void 고정_질문_형식이_틀리거나_상한을_넘으면_422() throws Exception {
        String id = createElder(FULL_ELDER);
        String url = "/elders/" + id + "/fixed-questions";

        call(post(url).content("""
                {"text": "식사하셨어요? 약은요?", "answerFrame": "YES_NO"}""")).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("FIXED_QUESTION_INVALID"));
        call(post(url).content("""
                {"text": "기분 어떠세요?", "answerFrame": "FREE", "notifyOptionIds": ["BAD"]}"""))
                .andExpect(status().isUnprocessableContent());
        call(post(url).content("""
                {"text": "약 드셨어요?", "answerFrame": "MEDICATION"}""")).andExpect(status().isUnprocessableContent());

        for (int i = 1; i <= 5; i++) {
            call(post(url).content("""
                    {"text": "질문 %d 하셨어요?", "answerFrame": "YES_NO"}""".formatted(i))).andExpect(status().isCreated());
        }
        call(post(url).content("""
                {"text": "여섯 번째요?", "answerFrame": "YES_NO"}""")).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("FIXED_QUESTION_LIMIT"));
    }

    // ---- 질문 구성 (연결점 2) ----

    @Test
    void 구성은_기본6_질병_고정으로_계산되고_바뀔_때만_새_버전이_된다() throws Exception {
        String id = createElder("""
                {"basic": {"displayName": "박영수"}, "conditions": [{"conditionId": "DIABETES"}]}""");
        String url = "/elders/" + id + "/question-config";

        call(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$.preview.expectedMainCount").value(7))
                .andExpect(jsonPath("$.preview.requirements[0].requirementId").value("BASE:SLEEP"))
                .andExpect(jsonPath("$.preview.requirements[6].requirementId").value("DISEASE:DIABETES"))
                .andExpect(jsonPath("$.active").doesNotExist())
                .andExpect(jsonPath("$.needsValidation").value(true));

        // 안부 시간이 없으면 확정할 수 없다
        call(put(url)).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("CONFIG_INVALID"));

        call(patch("/elders/" + id).content("""
                {"version": %d, "checkTimes": ["10:00"]}""".formatted(version(id)))).andExpect(status().isOk());
        long afterPatch = version(id);
        call(put(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$.active.version").value(1))
                .andExpect(jsonPath("$.needsValidation").value(false));
        call(put(url)).andExpect(jsonPath("$.active.version").value(1)); // 바뀐 게 없으면 그대로

        // 확정해도 어르신 수정 버전은 그대로라 보호자 화면이 409를 받지 않는다
        call(get("/elders/" + id)).andExpect(jsonPath("$.version").value(afterPatch))
                .andExpect(jsonPath("$.configNeedsValidation").value(false));

        String qid = JsonPath.read(call(post("/elders/" + id + "/fixed-questions").content("""
                {"text": "오늘 교회 다녀오셨어요?", "answerFrame": "YES_NO"}""")).andReturn().getResponse()
                .getContentAsString(), "$.id");
        call(get(url)).andExpect(jsonPath("$.needsValidation").value(true))
                .andExpect(jsonPath("$.preview.expectedMainCount").value(8))
                .andExpect(jsonPath("$.preview.requirements[7].requirementId").value("CUSTOM:" + qid + ":1"))
                .andExpect(jsonPath("$.preview.requirements[7].text").value("오늘 교회 다녀오셨어요?"));

        String body = call(put(url)).andExpect(jsonPath("$.active.version").value(2))
                .andReturn().getResponse().getContentAsString();
        String activeId = JsonPath.read(body, "$.active.configId");
        assertThat(elders.findById(UUID.fromString(id)).orElseThrow().getActiveQuestionConfigId())
                .isEqualTo(UUID.fromString(activeId));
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
