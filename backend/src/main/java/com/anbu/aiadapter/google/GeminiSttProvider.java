package com.anbu.aiadapter.google;

import com.anbu.aiadapter.AiCallLimiter;
import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.AnswerAnalysis;
import com.anbu.aiadapter.api.SttProvider;
import com.anbu.common.contract.AnswerClassification;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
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
import tools.jackson.databind.json.JsonMapper;

/**
 * Gemini 1회 호출로 대답 녹음을 전사·분류한다. {@code anbu.ai.provider=google}일 때 쓴다.
 * 설정은 {@code anbu.ai.google.stt.*}, 프롬프트는 packages/catalog/prompts의 복사본을 읽는다.
 * 실패하면 1회 다시 시도한다(03-spec §8.3).
 */
@Component
@ConditionalOnProperty(prefix = "anbu.ai", name = "provider", havingValue = "google")
public class GeminiSttProvider implements SttProvider {

    static final String URL = "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent";
    static final String LIMIT_NAME = "stt";
    static final String PROMPT = "catalog/prompts/answer-classify.v1.txt";

    /** 응답 형식을 API 수준에서 강제한다 (03-spec §7 분석 결과 형식). */
    private static final Map<String, Object> RESPONSE_SCHEMA = Map.of(
            "type", "OBJECT",
            "properties", Map.of(
                    "transcript", Map.of("type", "STRING"),
                    "answer", Map.of("type", "STRING", "enum",
                            Arrays.stream(AnswerClassification.values()).map(Enum::name).toList()),
                    "risk", Map.of("type", "BOOLEAN")),
            "required", List.of("transcript", "answer", "risk"));

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient client;
    private final String model;
    private final Integer dailyLimit;
    private final AiCallLimiter limiter;
    private final String prompt;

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
        this.prompt = readPrompt();
    }

    @Override
    public AnswerAnalysis transcribeAndClassify(byte[] audio, String mimeType, String question) {
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(
                        Map.of("inlineData", Map.of(
                                "mimeType", mimeType,
                                "data", Base64.getEncoder().encodeToString(audio))),
                        Map.of("text", prompt.replace("{question}", question))))),
                "generationConfig", Map.of(
                        "temperature", 0.0,
                        "responseMimeType", "application/json",
                        "responseSchema", RESPONSE_SCHEMA,
                        "thinkingConfig", Map.of("thinkingLevel", "medium")));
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

    private AnswerAnalysis call(Map<String, Object> body) {
        limiter.acquire(LIMIT_NAME, dailyLimit);
        GenerateResponse response = client.post().uri(URL, model).body(body).retrieve().body(GenerateResponse.class);
        try {
            String text = response.candidates().get(0).content().parts().get(0).text();
            Classification c = JSON.readValue(text, Classification.class);
            Objects.requireNonNull(c.transcript(), "transcript");
            Objects.requireNonNull(c.answer(), "answer");
            return new AnswerAnalysis(c.transcript(), c.answer(), c.risk());
        } catch (RuntimeException e) {
            // 후보·본문이 없거나, JSON이 아니거나, 필드가 빠졌거나, 분류 값이 계약에 없을 때
            throw new RestClientException("invalid stt response", e);
        }
    }

    private static String readPrompt() {
        try (InputStream in = GeminiSttProvider.class.getClassLoader().getResourceAsStream(PROMPT)) {
            if (in == null) {
                throw new IllegalStateException("prompt not found: " + PROMPT);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("prompt not readable: " + PROMPT, e);
        }
    }

    private static JdkClientHttpRequestFactory timeoutFactory(Duration timeout) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(timeout);
        return factory;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GenerateResponse(List<Candidate> candidates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Candidate(Content content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Content(List<Part> parts) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Part(String text) {
    }

    record Classification(String transcript, AnswerClassification answer, boolean risk) {
    }
}
