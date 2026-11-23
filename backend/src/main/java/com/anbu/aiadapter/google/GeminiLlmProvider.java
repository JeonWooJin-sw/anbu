package com.anbu.aiadapter.google;

import com.anbu.aiadapter.AiCallLimiter;
import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.LlmPurpose;
import com.anbu.aiadapter.google.GeminiSttProvider.GenerateResponse;
import java.time.Duration;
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

    /** 용도별 모델과, 그 용도의 시간 제한을 건 클라이언트. */
    private record Target(String model, RestClient client) {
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
            @Value("${anbu.ai.google.llm.daily-limit}") Integer dailyLimit,
            AiCallLimiter limiter) {
        this(apiKey, questionModel, summaryModel, dailyLimit, limiter,
                RestClient.builder().requestFactory(timeoutFactory(questionTimeout)),
                RestClient.builder().requestFactory(timeoutFactory(summaryTimeout)));
    }

    GeminiLlmProvider(String apiKey, String questionModel, String summaryModel, Integer dailyLimit,
            AiCallLimiter limiter, RestClient.Builder questionBuilder, RestClient.Builder summaryBuilder) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is empty (anbu.ai.provider=google)");
        }
        this.targets = Map.of(
                LlmPurpose.QUESTION,
                new Target(questionModel, questionBuilder.defaultHeader("x-goog-api-key", apiKey).build()),
                LlmPurpose.SUMMARY,
                new Target(summaryModel, summaryBuilder.defaultHeader("x-goog-api-key", apiKey).build()));
        this.dailyLimit = dailyLimit;
        this.limiter = limiter;
    }

    @Override
    public String generateText(LlmPurpose purpose, String prompt) {
        Target target = targets.get(purpose);
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of("responseMimeType", "application/json"));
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
}
