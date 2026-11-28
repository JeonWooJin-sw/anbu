package com.anbu.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.AnswerAnalysis;
import com.anbu.common.contract.AnswerClassification;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnswerAnalysisServiceTest {

    private static final String QUESTION = "어젯밤 잠은 잘 주무셨어요?";
    private static final byte[] AUDIO = {1, 2, 3};

    @Test
    void 정리한_MIME으로_전사하고_결과를_그대로_돌려준다() {
        AnswerAnalysis expected = new AnswerAnalysis("무릎이 좀 아파", AnswerClassification.NEGATIVE, false);
        List<Object> received = new ArrayList<>();
        AnswerAnalysisService service = new AnswerAnalysisService((audio, mimeType, question) -> {
            received.addAll(List.of(audio, mimeType, question));
            return expected;
        });

        AnswerAnalysis result = service.analyzeAnswer(QUESTION, AUDIO, "audio/webm;codecs=opus");

        assertThat(received).containsExactly(AUDIO, "audio/webm", QUESTION);
        assertThat(result).isSameAs(expected);
    }

    @Test
    void 형식이_없으면_webm으로_본다() {
        List<String> received = new ArrayList<>();
        AnswerAnalysisService service = new AnswerAnalysisService((audio, mimeType, question) -> {
            received.add(mimeType);
            return new AnswerAnalysis("네", AnswerClassification.POSITIVE, false);
        });

        service.analyzeAnswer(QUESTION, AUDIO, null);
        service.analyzeAnswer(QUESTION, AUDIO, " ");

        assertThat(received).containsExactly("audio/webm", "audio/webm");
    }

    @Test
    void 전사가_비어_있으면_분류와_상관없이_UNCONFIRMED로_본다() {
        AnswerAnalysisService service = new AnswerAnalysisService((audio, mimeType, question) ->
                new AnswerAnalysis(" ", AnswerClassification.POSITIVE, false));

        AnswerAnalysis result = service.analyzeAnswer(QUESTION, AUDIO, "audio/webm");

        assertThat(result).isEqualTo(new AnswerAnalysis("", AnswerClassification.UNCONFIRMED, false));
    }

    @Test
    void 전사가_실패하면_예외를_그대로_던진다() {
        AiUnavailableException failure = new AiUnavailableException("test", null);
        AnswerAnalysisService service = new AnswerAnalysisService((audio, mimeType, question) -> {
            throw failure;
        });

        assertThatThrownBy(() -> service.analyzeAnswer(QUESTION, AUDIO, "audio/webm")).isSameAs(failure);
    }
}
