package com.anbu.aiadapter.google;

import com.anbu.aiadapter.AiCallLimiter;
import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.SttProvider;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Gemini 전사 전용 모델(Interactions API) 1회 호출로 대답 녹음을 전사한다. {@code anbu.ai.provider=google}일 때 쓴다.
 * 설정은 {@code anbu.ai.google.stt.*}. 녹음은 Google 쪽에 저장하지 않게 요청한다({@code store: false}).
 * 실패하면 1회 다시 시도한다(03-spec §8.3).
 */
@Component
@ConditionalOnProperty(prefix = "anbu.ai", name = "provider", havingValue = "google")
public class GeminiSttProvider implements SttProvider {

    static final String URL = "https://generativelanguage.googleapis.com/v1beta/interactions";
    static final String LIMIT_NAME = "stt";
    static final String LANGUAGE = "ko-KR";

    private final RestClient client;
    private final String model;
    private final Integer dailyLimit;
    private final AiCallLimiter limiter;

    @Autowired
    public GeminiSttProvider(
            @Value("${anbu.ai.google.stt.api-key}") String apiKey,
            @Value("${anbu.ai.google.stt.model}") String model,
            @Value("${anbu.ai.google.stt.timeout}") Duration timeout,
            @Value("${anbu.ai.google.stt.daily-limit}") Integer dailyLimit,
            AiCallLimiter limiter) {
        this(apiKey, model, dailyLimit, limiter, RestClient.builder().requestFactory(timeoutFactory(timeout)));
    }

    GeminiSttProvider(String apiKey, String model, Integer dailyLimit, AiCallLimiter limiter,
            RestClient.Builder builder) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is empty (anbu.ai.provider=google)");
        }
        this.client = builder.defaultHeader("x-goog-api-key", apiKey).build();
        this.model = model;
        this.dailyLimit = dailyLimit;
        this.limiter = limiter;
    }

    @Override
    public String transcribe(byte[] audio, String mimeType) {
        Map<String, Object> body = Map.of(
                "model", model,
                "store", false,
                "input", List.of(Map.of(
                        "type", "audio",
                        "data", Base64.getEncoder().encodeToString(audio),
                        "mime_type", mimeType)),
                "generation_config", Map.of(
                        "transcription_config", Map.of("language_codes", List.of(LANGUAGE))));
        try {
            return call(body);
        } catch (RestClientException first) {
            try {
                return call(body);
            } catch (RestClientException second) {
                throw new AiUnavailableException("stt failed", second);
            }
        }
    }

    private String call(Map<String, Object> body) {
        limiter.acquire(LIMIT_NAME, dailyLimit);
        Interaction response = client.post().uri(URL).body(body).retrieve().body(Interaction.class);
        try {
            if (!"completed".equals(response.status())) {
                throw new IllegalStateException("status " + response.status());
            }
            // 전사 문장은 model_output 단계의 text 조각에 들어온다. 말소리가 없으면 비어 있다
            StringBuilder text = new StringBuilder();
            for (Step step : Objects.requireNonNull(response.steps(), "steps")) {
                if ("model_output".equals(step.type()) && step.content() != null) {
                    step.content().forEach(part -> text.append(Objects.requireNonNullElse(part.text(), "")));
                }
            }
            return text.toString().strip();
        } catch (RuntimeException e) {
            // 본문이 없거나, 끝나지 않았거나, 단계 목록이 빠졌을 때
            throw new RestClientException("invalid stt response", e);
        }
    }

    private static JdkClientHttpRequestFactory timeoutFactory(Duration timeout) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(timeout);
        return factory;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Interaction(String status, List<Step> steps) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Step(String type, List<StepContent> content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record StepContent(String type, String text) {
    }
}
