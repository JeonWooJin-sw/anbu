package com.anbu.analysis;

import com.anbu.aiadapter.api.AnswerAnalysis;
import com.anbu.aiadapter.api.SttProvider;
import com.anbu.analysis.api.AnswerAnalyzer;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** 녹음 형식을 정리해 전사·분류(외부 AI)를 부르고 결과를 그대로 돌려준다. 실패하면 예외가 그대로 나간다. */
@Service
public class AnswerAnalysisService implements AnswerAnalyzer {

    private final SttProvider stt;

    public AnswerAnalysisService(SttProvider stt) {
        this.stt = stt;
    }

    @Override
    public AnswerAnalysis analyzeAnswer(String questionText, byte[] audio, String mimeType) {
        return stt.transcribeAndClassify(audio, baseMimeType(mimeType), questionText);
    }

    /** 형식이 없으면 계약(openapi 녹음 파트)대로 webm으로 본다. */
    static final String DEFAULT_MIME_TYPE = "audio/webm";

    // "audio/webm;codecs=opus" → "audio/webm"
    private static String baseMimeType(String mimeType) {
        if (mimeType == null || mimeType.isBlank()) {
            return DEFAULT_MIME_TYPE;
        }
        int semicolon = mimeType.indexOf(';');
        String base = semicolon < 0 ? mimeType : mimeType.substring(0, semicolon);
        return base.strip().toLowerCase(Locale.ROOT);
    }
}
