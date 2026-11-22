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
import com.anbu.aiadapter.api.AnswerAnalysis;
import com.anbu.common.contract.AnswerClassification;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiSttProviderTest {

    private static final String MODEL = "gemini-3.5-flash-lite";
    private static final String URL =
            "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";
    /** 한도 없음: DB를 쓰지 않는다. */
    private static final AiCallLimiter NO_LIMIT = new AiCallLimiter(null, null);

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    private GeminiSttProvider stt(AiCallLimiter limiter) {
        return new GeminiSttProvider("test-key", MODEL, null, limiter, builder);
    }

    /** Gemini 응답: 분류 JSON이 문자열로 candidates[0].content.parts[0].text에 들어온다. */
    private static String reply(String classification) {
        return "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":"
                + "\"" + classification.replace("\"", "\\\"") + "\"}]}}]}";
    }

    @Test
    void 녹음과_질문을_보내고_분류_결과를_돌려준다() {
        server.expect(requestTo(URL))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.contents[0].parts[0].inlineData.mimeType").value("audio/webm"))
                .andExpect(jsonPath("$.contents[0].parts[0].inlineData.data").value("AQID"))
                .andExpect(jsonPath("$.contents[0].parts[1].text")
                        .value(Matchers.containsString("질문: 오늘 아픈 곳은 없으세요?")))
                .andExpect(jsonPath("$.generationConfig.responseSchema.properties.answer.enum")
                        .value(Matchers.contains("POSITIVE", "NEGATIVE", "UNCONFIRMED")))
                .andRespond(withSuccess(
                        reply("{\"transcript\":\"무릎이 좀 아파\",\"answer\":\"NEGATIVE\",\"risk\":false}"),
                        MediaType.APPLICATION_JSON));

        AnswerAnalysis result = stt(NO_LIMIT).transcribeAndClassify(new byte[] {1, 2, 3}, "audio/webm", "오늘 아픈 곳은 없으세요?");

        assertThat(result).isEqualTo(new AnswerAnalysis("무릎이 좀 아파", AnswerClassification.NEGATIVE, false));
        server.verify();
    }

    @Test
    void 두_번_실패하면_AiUnavailableException을_던진다() {
        server.expect(twice(), requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> stt(NO_LIMIT).transcribeAndClassify(new byte[] {1}, "audio/webm", "질문"))
                .isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 형식이_틀린_응답은_실패로_본다() {
        server.expect(once(), requestTo(URL)).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(
                reply("{\"transcript\":\"네\",\"answer\":\"GOOD\",\"risk\":false}"), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> stt(NO_LIMIT).transcribeAndClassify(new byte[] {1}, "audio/webm", "질문"))
                .isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 분류나_전사가_빠진_응답은_실패로_본다() {
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(
                reply("{\"transcript\":\"네\",\"answer\":null,\"risk\":false}"), MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(
                reply("{\"answer\":\"POSITIVE\",\"risk\":false}"), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> stt(NO_LIMIT).transcribeAndClassify(new byte[] {1}, "audio/webm", "질문"))
                .isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 한도에_닿으면_호출하지_않고_실패한다() {
        server.expect(never(), requestTo(URL));
        AiCallLimiter full = new AiCallLimiter(null, null) {
            @Override
            public void acquire(String provider, Integer dailyLimit) {
                throw new AiUnavailableException("limit", null);
            }
        };

        assertThatThrownBy(() -> stt(full).transcribeAndClassify(new byte[] {1}, "audio/webm", "질문"))
                .isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 키가_비어_있으면_만들어지지_않는다() {
        assertThatThrownBy(() -> new GeminiSttProvider(" ", MODEL, null, NO_LIMIT, builder))
                .isInstanceOf(IllegalStateException.class);
    }
}
