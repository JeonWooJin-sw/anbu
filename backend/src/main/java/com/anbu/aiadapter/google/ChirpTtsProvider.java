package com.anbu.aiadapter.google;

import com.anbu.aiadapter.AiCallLimiter;
import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.TtsProvider;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Google Text-to-Speech(Chirp 3 HD)로 mp3를 만든다. {@code anbu.ai.provider=google}일 때 쓴다.
 * 설정은 {@code anbu.ai.google.tts.*}. 실패하면 1회 다시 시도한다(03-spec §8.3).
 */
@Component
@ConditionalOnProperty(prefix = "anbu.ai", name = "provider", havingValue = "google")
public class ChirpTtsProvider implements TtsProvider {

    static final String URL = "https://texttospeech.googleapis.com/v1/text:synthesize";
    static final String LIMIT_NAME = "tts";

    private final RestClient client;
    private final String voice;
    private final Integer dailyLimit;
    private final AiCallLimiter limiter;

    @Autowired
    public ChirpTtsProvider(
            @Value("${anbu.ai.google.tts.api-key}") String apiKey,
            @Value("${anbu.ai.google.tts.voice}") String voice,
            @Value("${anbu.ai.google.tts.timeout}") Duration timeout,
            @Value("${anbu.ai.google.tts.daily-limit}") Integer dailyLimit,
            AiCallLimiter limiter) {
        this(apiKey, voice, dailyLimit, limiter, RestClient.builder().requestFactory(timeoutFactory(timeout)));
    }

    ChirpTtsProvider(String apiKey, String voice, Integer dailyLimit, AiCallLimiter limiter,
            RestClient.Builder builder) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GOOGLE_TTS_API_KEY is empty (anbu.ai.provider=google)");
        }
        this.client = builder.defaultHeader("X-Goog-Api-Key", apiKey).build();
        this.voice = voice;
        this.dailyLimit = dailyLimit;
        this.limiter = limiter;
    }

    @Override
    public byte[] synthesize(String text, double speakingRate) {
        Map<String, Object> body = Map.of(
                "input", Map.of("text", text),
                "voice", Map.of("languageCode", "ko-KR", "name", voice),
                "audioConfig", Map.of("audioEncoding", "MP3", "speakingRate", speakingRate));
        try {
            return call(body);
        } catch (RestClientException first) {
            try {
                return call(body);
            } catch (RestClientException second) {
                throw new AiUnavailableException("tts failed", second);
            }
        }
    }

    private byte[] call(Map<String, Object> body) {
        limiter.acquire(LIMIT_NAME, dailyLimit);
        Response response = client.post().uri(URL).body(body).retrieve().body(Response.class);
        if (response == null || response.audioContent() == null || response.audioContent().isBlank()) {
            throw new RestClientException("empty audioContent");
        }
        try {
            return Base64.getDecoder().decode(response.audioContent());
        } catch (IllegalArgumentException e) {
            throw new RestClientException("invalid audioContent", e);
        }
    }

    private static JdkClientHttpRequestFactory timeoutFactory(Duration timeout) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(timeout);
        return factory;
    }

    record Response(String audioContent) {
    }
}
