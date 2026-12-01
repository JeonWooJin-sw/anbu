package com.anbu.aiadapter.google;

import com.anbu.aiadapter.AiCallLimiter;
import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.LlmPurpose;
import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.UnconfirmedReason;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Gemini로 문장을 만든다. {@code anbu.ai.provider=google}일 때 쓴다.
 * 설정은 {@code anbu.ai.google.llm.*}이고 용도마다 모델·시간 제한이 다르다. 실패하면 1회 다시 시도한다(03-spec §8.3).
 */
@Component
@ConditionalOnProperty(prefix = "anbu.ai", name = "provider", havingValue = "google")
public class GeminiLlmProvider implements LlmProvider {

    static final String URL = "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent";
    static final String LIMIT_NAME = "llm";

    private static final Map<String, Object> JSON_ONLY = Map.of("responseMimeType", "application/json");

    /** 대답 분류: 응답 형식을 API 수준에서 강제한다 (03-spec §7 분석 결과의 transcript·answer·risk·unconfirmedReason). */
    private static final Map<String, Object> CLASSIFY_CONFIG = Map.of(
            "responseMimeType", "application/json",
            "responseSchema", Map.of(
                    "type", "OBJECT",
                    "properties", Map.of(
                            "transcript", Map.of("type", "STRING"),
                            "answer", Map.of("type", "STRING", "enum",
                                    Arrays.stream(AnswerClassification.values()).map(Enum::name).toList()),
                            "risk", Map.of("type", "BOOLEAN"),
                            "unconfirmedReason", Map.of("type", "STRING", "nullable", true, "enum",
                                    Arrays.stream(UnconfirmedReason.values()).map(Enum::name).toList())),
                    "required", List.of("transcript", "answer", "risk")),
            "thinkingConfig", Map.of("thinkingLevel", "medium"));

    /** 용도별 모델, 그 용도의 시간 제한을 건 클라이언트, 생성 설정. */
    private record Target(String model, RestClient client, Map<String, Object> generationConfig) {
    }

    private final Map<LlmPurpose, Target> targets;
    private final Integer dailyLimit;
    private final AiCallLimiter limiter;

    @Autowired
    public GeminiLlmProvider(
            @Value("${anbu.ai.google.llm.api-key}") String apiKey,
            @Value("${anbu.ai.google.llm.question-model}") String questionModel,
            @Value("${anbu.ai.google.llm.question-timeout}") Duration questionTimeout,
            @Value("${anbu.ai.google.llm.summary-model}") String summaryModel,
            @Value("${anbu.ai.google.llm.summary-timeout}") Duration summaryTimeout,
            @Value("${anbu.ai.google.llm.classify-model}") String classifyModel,
            @Value("${anbu.ai.google.llm.classify-timeout}") Duration classifyTimeout,
            @Value("${anbu.ai.google.llm.daily-limit}") Integer dailyLimit,
            AiCallLimiter limiter) {
        this(apiKey, questionModel, summaryModel, classifyModel, dailyLimit, limiter,
                RestClient.builder().requestFactory(timeoutFactory(questionTimeout)),
                RestClient.builder().requestFactory(timeoutFactory(summaryTimeout)),
                RestClient.builder().requestFactory(timeoutFactory(classifyTimeout)));
    }

    GeminiLlmProvider(String apiKey, String questionModel, String summaryModel, String classifyModel,
            Integer dailyLimit, AiCallLimiter limiter, RestClient.Builder questionBuilder,
            RestClient.Builder summaryBuilder, RestClient.Builder classifyBuilder) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is empty (anbu.ai.provider=google)");
        }
        this.targets = Map.of(
                LlmPurpose.QUESTION, new Target(questionModel,
                        questionBuilder.defaultHeader("x-goog-api-key", apiKey).build(), JSON_ONLY),
                LlmPurpose.SUMMARY, new Target(summaryModel,
                        summaryBuilder.defaultHeader("x-goog-api-key", apiKey).build(), JSON_ONLY),
                LlmPurpose.CLASSIFY, new Target(classifyModel,
                        classifyBuilder.defaultHeader("x-goog-api-key", apiKey).build(), CLASSIFY_CONFIG));
        this.dailyLimit = dailyLimit;
        this.limiter = limiter;
    }

    @Override
    public String generateText(LlmPurpose purpose, String prompt) {
        Target target = targets.get(purpose);
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", target.generationConfig());
        try {
            return call(target, body);
        } catch (RestClientException first) {
            try {
                return call(target, body);
            } catch (RestClientException second) {
                throw new AiUnavailableException("llm failed", second);
            }
        }
    }

    private String call(Target target, Map<String, Object> body) {
        limiter.acquire(LIMIT_NAME, dailyLimit);
        GenerateResponse response = target.client().post().uri(URL, target.model()).body(body).retrieve()
                .body(GenerateResponse.class);
        String text;
        try {
            text = response.candidates().get(0).content().parts().get(0).text();
        } catch (RuntimeException e) {
            throw new RestClientException("invalid llm response", e);
        }
        if (text == null || text.isBlank()) {
            throw new RestClientException("empty llm response");
        }
        return text;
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
}
