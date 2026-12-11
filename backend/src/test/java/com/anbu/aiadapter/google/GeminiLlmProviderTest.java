package com.anbu.aiadapter.google;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.twice;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.anbu.aiadapter.AiCallLimiter;
import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.LlmPurpose;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiLlmProviderTest {

    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String QUESTION_URL = BASE + "q-model:generateContent";
    private static final String SUMMARY_URL = BASE + "s-model:generateContent";
    private static final String CLASSIFY_URL = BASE + "c-model:generateContent";
    /** 한도 없음: DB를 쓰지 않는다. */
    private static final AiCallLimiter NO_LIMIT = new AiCallLimiter(null, null);

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    private GeminiLlmProvider llm(AiCallLimiter limiter) {
        return new GeminiLlmProvider("test-key", "q-model", "low", "s-model", "high", "c-model", "medium",
                null, limiter, builder, builder, builder);
    }

    private static String reply(String text) {
        return "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + text.replace("\"", "\\\"") + "\"}]}}]}";
    }

    @Test
    void 용도에_맞는_모델과_생각_단계로_프롬프트를_보내고_받은_문자열을_돌려준다() {
        server.expect(requestTo(QUESTION_URL))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("질문 프롬프트"))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.generationConfig.thinkingConfig.thinkingLevel").value("low"))
                .andRespond(withSuccess(reply("{\"questions\":[]}"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(SUMMARY_URL))
                .andExpect(jsonPath("$.generationConfig.thinkingConfig.thinkingLevel").value("high"))
                .andRespond(withSuccess(reply("{\"oneLine\":\"\"}"), MediaType.APPLICATION_JSON));
        var llm = llm(NO_LIMIT);

        assertThat(llm.generateText(LlmPurpose.QUESTION, "질문 프롬프트")).isEqualTo("{\"questions\":[]}");
        assertThat(llm.generateText(LlmPurpose.SUMMARY, "요약 프롬프트")).isEqualTo("{\"oneLine\":\"\"}");
        server.verify();
    }

    @Test
    void 분류_용도는_응답_형식과_생각_단계를_함께_보낸다() {
        server.expect(requestTo(CLASSIFY_URL))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("분류 프롬프트"))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.generationConfig.responseSchema.properties.transcript.type").value("STRING"))
                .andExpect(jsonPath("$.generationConfig.responseSchema.properties.answer.enum")
                        .value(Matchers.contains("POSITIVE", "NEGATIVE", "UNCONFIRMED")))
                .andExpect(jsonPath("$.generationConfig.responseSchema.properties.unconfirmedReason.enum")
                        .value(Matchers.contains("AMBIGUOUS", "UNRECOGNIZED")))
                .andExpect(jsonPath("$.generationConfig.responseSchema.required")
                        .value(Matchers.contains("transcript", "answer", "risk")))
                .andExpect(jsonPath("$.generationConfig.thinkingConfig.thinkingLevel").value("medium"))
                .andRespond(withSuccess(reply("{\"answer\":\"NEGATIVE\",\"risk\":false}"),
                        MediaType.APPLICATION_JSON));

        assertThat(llm(NO_LIMIT).generateText(LlmPurpose.CLASSIFY, "분류 프롬프트"))
                .isEqualTo("{\"answer\":\"NEGATIVE\",\"risk\":false}");
        server.verify();
    }

    @Test
    void 두_번_실패하면_AiUnavailableException을_던진다() {
        server.expect(twice(), requestTo(QUESTION_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> llm(NO_LIMIT).generateText(LlmPurpose.QUESTION, "p"))
                .isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 본문이_없거나_빈_응답은_실패로_본다() {
        server.expect(once(), requestTo(SUMMARY_URL)).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(SUMMARY_URL)).andRespond(withSuccess(reply(""), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> llm(NO_LIMIT).generateText(LlmPurpose.SUMMARY, "p"))
                .isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 한도에_닿으면_호출하지_않고_실패한다() {
        server.expect(never(), requestTo(QUESTION_URL));
        AiCallLimiter full = new AiCallLimiter(null, null) {
            @Override
            public void acquire(String provider, Integer dailyLimit) {
                throw new AiUnavailableException("limit", null);
            }
        };

        assertThatThrownBy(() -> llm(full).generateText(LlmPurpose.QUESTION, "p"))
                .isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 키가_비어_있으면_만들어지지_않는다() {
        assertThatThrownBy(() -> new GeminiLlmProvider(" ", "q", "medium", "s", "medium", "c", "medium",
                null, NO_LIMIT, builder, builder, builder))
                .isInstanceOf(IllegalStateException.class);
    }
}
