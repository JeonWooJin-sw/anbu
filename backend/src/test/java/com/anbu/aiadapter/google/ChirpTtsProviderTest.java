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

class ChirpTtsProviderTest {

    private static final String VOICE = "ko-KR-Chirp3-HD-Aoede";
    private static final String AUDIO_123 = "{\"audioContent\":\"AQID\"}";
    /** 한도 없음: DB를 쓰지 않는다. */
    private static final AiCallLimiter NO_LIMIT = new AiCallLimiter(null, null);

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    private ChirpTtsProvider tts(AiCallLimiter limiter) {
        return new ChirpTtsProvider("test-key", VOICE, null, limiter, builder);
    }

    @Test
    void 문장과_발화_속도를_보내고_받은_음성을_디코딩한다() {
        server.expect(requestTo(ChirpTtsProvider.URL))
                .andExpect(header("X-Goog-Api-Key", "test-key"))
                .andExpect(jsonPath("$.input.text").value("오늘 기분은 괜찮으세요?"))
                .andExpect(jsonPath("$.voice.name").value(VOICE))
                .andExpect(jsonPath("$.audioConfig.speakingRate").value(0.85))
                .andRespond(withSuccess(AUDIO_123, MediaType.APPLICATION_JSON));

        assertThat(tts(NO_LIMIT).synthesize("오늘 기분은 괜찮으세요?", 0.85)).containsExactly(1, 2, 3);
        server.verify();
    }

    @Test
    void 두_번_실패하면_AiUnavailableException을_던진다() {
        server.expect(twice(), requestTo(ChirpTtsProvider.URL)).andRespond(withServerError());

        assertThatThrownBy(() -> tts(NO_LIMIT).synthesize("가", 0.85)).isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 음성이_비거나_깨진_응답은_실패로_본다() {
        server.expect(once(), requestTo(ChirpTtsProvider.URL))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(ChirpTtsProvider.URL))
                .andRespond(withSuccess("{\"audioContent\":\"%%%\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> tts(NO_LIMIT).synthesize("가", 0.85)).isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 한도에_닿으면_호출하지_않고_실패한다() {
        server.expect(never(), requestTo(ChirpTtsProvider.URL));
        AiCallLimiter full = new AiCallLimiter(null, null) {
            @Override
            public void acquire(String provider, Integer dailyLimit) {
                throw new AiUnavailableException("limit", null);
            }
        };

        assertThatThrownBy(() -> tts(full).synthesize("가", 0.85)).isInstanceOf(AiUnavailableException.class);
        server.verify();
    }

    @Test
    void 키가_비어_있으면_만들어지지_않는다() {
        assertThatThrownBy(() -> new ChirpTtsProvider(" ", VOICE, null, NO_LIMIT, builder))
                .isInstanceOf(IllegalStateException.class);
    }
}
