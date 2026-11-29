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
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiSttProviderTest {

    private static final String MODEL = "gemini-3.5-transcribe";
    private static final String URL = "https://generativelanguage.googleapis.com/v1beta/interactions";
    /** 한도 없음: DB를 쓰지 않는다. */
    private static final AiCallLimiter NO_LIMIT = new AiCallLimiter(null, null);

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    private GeminiSttProvider stt(AiCallLimiter limiter) {
        return new GeminiSttProvider("test-key", MODEL, null, limiter, builder);
    }

    /** Interactions API 응답: 전사 문장이 model_output 단계의 text 조각에 들어온다. */
    private static String reply(String transcript) {
        return "{\"status\":\"completed\",\"steps\":[{\"type\":\"model_output\",\"content\":"
                + "[{\"type\":\"text\",\"text\":\"" + transcript + "\"}]}]}";
    }

    @Test
    void 녹음을_보내고_전사_문장을_돌려준다() {
        server.expect(requestTo(URL))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.model").value(MODEL))
                .andExpect(jsonPath("$.store").value(false))
                .andExpect(jsonPath("$.input[0].type").value("audio"))
                .andExpect(jsonPath("$.input[0].mime_type").value("audio/webm"))
                .andExpect(jsonPath("$.input[0].data").value("AQID"))
                .andExpect(jsonPath("$.generation_config.transcription_config.language_codes[0]").value("ko-KR"))
                .andRespond(withSuccess(reply("무릎이 좀 아파"), MediaType.APPLICATION_JSON));

        assertThat(stt(NO_LIMIT).transcribe(new byte[] {1, 2, 3}, "audio/webm")).isEqualTo("무릎이 좀 아파");
        server.verify();
    }

    @Test
    void 말소리가_없으면_빈_문자열을_돌려준다() {
        server.expect(requestTo(URL)).andRespond(withSuccess(reply(""), MediaType.APPLICATION_JSON));

        assertThat(stt(NO_LIMIT).transcribe(new byte[] {1}, "audio/webm")).isEmpty();
        server.verify();
    }

    @Test
    void 두_번_실패하면_AiUnavailableException을_던진다() {
        server.expect(twice(), requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> stt(NO_LIMIT).transcribe(new byte[] {1}, "audio/webm"))
                .isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 끝나지_않았거나_단계가_빠진_응답은_실패로_본다() {
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(
                "{\"status\":\"in_progress\",\"steps\":[]}", MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(
                "{\"status\":\"completed\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> stt(NO_LIMIT).transcribe(new byte[] {1}, "audio/webm"))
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

        assertThatThrownBy(() -> stt(full).transcribe(new byte[] {1}, "audio/webm"))
                .isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 키가_비어_있으면_만들어지지_않는다() {
        assertThatThrownBy(() -> new GeminiSttProvider(" ", MODEL, null, NO_LIMIT, builder))
                .isInstanceOf(IllegalStateException.class);
    }
}
