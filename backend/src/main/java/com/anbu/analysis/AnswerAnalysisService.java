package com.anbu.analysis;

import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.AnswerAnalysis;
import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.LlmPurpose;
import com.anbu.aiadapter.api.SttProvider;
import com.anbu.analysis.api.AnswerAnalyzer;
import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.UnconfirmedReason;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * 대답 녹음을 전사(STT)한 뒤, 녹음 없이 전사 문장만으로 질문에 맞게 바로잡고 분류(LLM)한다. 실패하면 예외가 그대로 나간다.
 * 돌려주는 전사는 LLM이 바로잡은 문장이다.
 * 분류 프롬프트는 packages/catalog/prompts의 복사본을 읽는다.
 */
@Service
public class AnswerAnalysisService implements AnswerAnalyzer {

    static final String PROMPT = "catalog/prompts/answer-classify.v5.txt";

    /** 형식이 없으면 계약(openapi 녹음 파트)대로 webm으로 본다. */
    static final String DEFAULT_MIME_TYPE = "audio/webm";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final SttProvider stt;
    private final LlmProvider llm;
    private final String prompt;

    public AnswerAnalysisService(SttProvider stt, LlmProvider llm) {
        this.stt = stt;
        this.llm = llm;
        this.prompt = readPrompt();
    }

    @Override
    public AnswerAnalysis analyzeAnswer(String questionText, Category category, byte[] audio, String mimeType) {
        String transcript = stt.transcribe(audio, baseMimeType(mimeType));
        // 알아들은 말이 없으면 분류를 부르지 않고 인식 실패(UNRECOGNIZED)로 본다
        if (transcript == null || transcript.isBlank()) {
            return new AnswerAnalysis("", AnswerClassification.UNCONFIRMED, false, UnconfirmedReason.UNRECOGNIZED);
        }
        String response = llm.generateText(LlmPurpose.CLASSIFY, prompt
                .replace("{question}", questionText)
                .replace("{category}", category.name())
                .replace("{transcript}", transcript));
        try {
            Classification c = JSON.readValue(response, Classification.class);
            Objects.requireNonNull(c.transcript(), "transcript");
            Objects.requireNonNull(c.answer(), "answer");
            UnconfirmedReason reason = c.answer() == AnswerClassification.UNCONFIRMED
                    ? (c.unconfirmedReason() != null ? c.unconfirmedReason() : UnconfirmedReason.UNRECOGNIZED)
                    : null;
            return new AnswerAnalysis(c.transcript(), c.answer(), c.risk(), reason);
        } catch (JacksonException | NullPointerException e) {
            // JSON이 아니거나, 바로잡은 전사나 분류가 빠졌거나, 분류 값이 계약에 없을 때
            throw new AiUnavailableException("invalid classification", e);
        }
    }

    // "audio/webm;codecs=opus" → "audio/webm"
    private static String baseMimeType(String mimeType) {
        if (mimeType == null || mimeType.isBlank()) {
            return DEFAULT_MIME_TYPE;
        }
        int semicolon = mimeType.indexOf(';');
        String base = semicolon < 0 ? mimeType : mimeType.substring(0, semicolon);
        return base.strip().toLowerCase(Locale.ROOT);
    }

    private static String readPrompt() {
        try (InputStream in = AnswerAnalysisService.class.getClassLoader().getResourceAsStream(PROMPT)) {
            if (in == null) {
                throw new IllegalStateException("prompt not found: " + PROMPT);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("prompt not readable: " + PROMPT, e);
        }
    }

    record Classification(String transcript, AnswerClassification answer, boolean risk,
            UnconfirmedReason unconfirmedReason) {
    }
}
