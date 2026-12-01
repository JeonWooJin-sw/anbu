package com.anbu.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.AnswerAnalysis;
import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.LlmPurpose;
import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.UnconfirmedReason;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnswerAnalysisServiceTest {

    private static final String QUESTION = "오늘 몸에 아프거나 불편한 곳이 있으세요?";
    private static final byte[] AUDIO = {1, 2, 3};
    private static final LlmProvider NEGATIVE =
            (purpose, prompt) -> "{\"transcript\":\"네\",\"answer\":\"NEGATIVE\",\"risk\":false}";

    @Test
    void 전사한_문장을_질문_카테고리와_함께_분류하고_바로잡은_문장을_돌려준다() {
        List<Object> sttReceived = new ArrayList<>();
        List<Object> llmReceived = new ArrayList<>();
        AnswerAnalysisService service = new AnswerAnalysisService(
                (audio, mimeType) -> {
                    sttReceived.addAll(List.of(audio, mimeType));
                    return "무르비 좀 아파";
                },
                (purpose, prompt) -> {
                    llmReceived.addAll(List.of(purpose, prompt));
                    return "{\"transcript\":\"무릎이 좀 아파\",\"answer\":\"NEGATIVE\",\"risk\":false}";
                });

        AnswerAnalysis result = service.analyzeAnswer(QUESTION, Category.PAIN, AUDIO, "audio/webm;codecs=opus");

        assertThat(sttReceived).containsExactly(AUDIO, "audio/webm");
        assertThat(llmReceived.get(0)).isEqualTo(LlmPurpose.CLASSIFY);
        assertThat((String) llmReceived.get(1))
                .contains("질문: " + QUESTION, "질문 종류: PAIN", "대답: 무르비 좀 아파")
                .doesNotContain("{question}", "{category}", "{transcript}");
        assertThat(result).isEqualTo(new AnswerAnalysis("무릎이 좀 아파", AnswerClassification.NEGATIVE, false, null));
    }

    @Test
    void 형식이_없으면_webm으로_본다() {
        List<String> received = new ArrayList<>();
        AnswerAnalysisService service = new AnswerAnalysisService((audio, mimeType) -> {
            received.add(mimeType);
            return "네";
        }, NEGATIVE);

        service.analyzeAnswer(QUESTION, Category.PAIN, AUDIO, null);
        service.analyzeAnswer(QUESTION, Category.PAIN, AUDIO, " ");

        assertThat(received).containsExactly("audio/webm", "audio/webm");
    }

    @Test
    void 전사가_비어_있으면_분류를_부르지_않고_UNCONFIRMED로_본다() {
        List<LlmPurpose> called = new ArrayList<>();
        AnswerAnalysisService service = new AnswerAnalysisService((audio, mimeType) -> " ",
                (purpose, prompt) -> {
                    called.add(purpose);
                    return "{\"transcript\":\"네\",\"answer\":\"POSITIVE\",\"risk\":false}";
                });

        AnswerAnalysis result = service.analyzeAnswer(QUESTION, Category.PAIN, AUDIO, "audio/webm");

        assertThat(result).isEqualTo(
                new AnswerAnalysis("", AnswerClassification.UNCONFIRMED, false, UnconfirmedReason.UNRECOGNIZED));
        assertThat(called).isEmpty();
    }

    @Test
    void UNCONFIRMED일_때_응답_모호함과_인식_실패를_사유로_구분한다() {
        AnswerAnalysisService ambiguous = new AnswerAnalysisService((audio, mimeType) -> "그냥 그래요",
                (purpose, prompt) -> "{\"transcript\":\"그냥 그래요\",\"answer\":\"UNCONFIRMED\",\"risk\":false,\"unconfirmedReason\":\"AMBIGUOUS\"}");
        AnswerAnalysisService unrecognized = new AnswerAnalysisService((audio, mimeType) -> "어 음 치직",
                (purpose, prompt) -> "{\"transcript\":\"어 음 치직\",\"answer\":\"UNCONFIRMED\",\"risk\":false,\"unconfirmedReason\":\"UNRECOGNIZED\"}");
        AnswerAnalysisService missingReason = new AnswerAnalysisService((audio, mimeType) -> "글쎄요",
                (purpose, prompt) -> "{\"transcript\":\"글쎄요\",\"answer\":\"UNCONFIRMED\",\"risk\":false}");
        AnswerAnalysisService positiveWithReason = new AnswerAnalysisService((audio, mimeType) -> "잘 잤어요",
                (purpose, prompt) -> "{\"transcript\":\"잘 잤어요\",\"answer\":\"POSITIVE\",\"risk\":false,\"unconfirmedReason\":\"AMBIGUOUS\"}");

        assertThat(ambiguous.analyzeAnswer(QUESTION, Category.MOOD, AUDIO, "audio/webm").unconfirmedReason())
                .isEqualTo(UnconfirmedReason.AMBIGUOUS);
        assertThat(unrecognized.analyzeAnswer(QUESTION, Category.MOOD, AUDIO, "audio/webm").unconfirmedReason())
                .isEqualTo(UnconfirmedReason.UNRECOGNIZED);
        assertThat(missingReason.analyzeAnswer(QUESTION, Category.MOOD, AUDIO, "audio/webm").unconfirmedReason())
                .isEqualTo(UnconfirmedReason.UNRECOGNIZED);
        assertThat(positiveWithReason.analyzeAnswer(QUESTION, Category.SLEEP, AUDIO, "audio/webm").unconfirmedReason())
                .isNull();
    }

    @Test
    void 분류_결과가_형식에_맞지_않으면_AiUnavailableException을_던진다() {
        for (String invalid : List.of("not json", "{\"transcript\":\"네\",\"risk\":false}",
                "{\"transcript\":\"네\",\"answer\":\"GOOD\",\"risk\":false}", "{\"answer\":\"NEGATIVE\",\"risk\":false}")) {
            AnswerAnalysisService service = new AnswerAnalysisService((audio, mimeType) -> "네",
                    (purpose, prompt) -> invalid);

            assertThatThrownBy(() -> service.analyzeAnswer(QUESTION, Category.PAIN, AUDIO, "audio/webm"))
                    .as(invalid).isInstanceOf(AiUnavailableException.class);
        }
    }

    @Test
    void 전사나_분류가_실패하면_예외를_그대로_던진다() {
        AiUnavailableException failure = new AiUnavailableException("test", null);
        AnswerAnalysisService sttDown = new AnswerAnalysisService((audio, mimeType) -> {
            throw failure;
        }, NEGATIVE);
        AnswerAnalysisService llmDown = new AnswerAnalysisService((audio, mimeType) -> "네", (purpose, prompt) -> {
            throw failure;
        });

        assertThatThrownBy(() -> sttDown.analyzeAnswer(QUESTION, Category.PAIN, AUDIO, "audio/webm")).isSameAs(failure);
        assertThatThrownBy(() -> llmDown.analyzeAnswer(QUESTION, Category.PAIN, AUDIO, "audio/webm")).isSameAs(failure);
    }
}
