package com.anbu.account;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.anbu.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** 프로필을 지정하지 않으면 테스트 보호자가 꺼져 있어, 토큰 없는 보호자 요청은 401이다. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GuardianAuthDefaultTest {

    @Autowired MockMvc mvc;

    @Test
    void 기본_설정에서는_보호자_API가_401() throws Exception {
        mvc.perform(post("/guardian/elders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "이고령", "guardianPhone": "010-0000-0000", "diseases": ["HYPERTENSION"], "consent": true}
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }
}
