package com.anbu.analysis.api;

import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.AnswerAnalysis;

/**
 * 대답 녹음을 전사·분류해 돌려준다 (03-spec §7 {@code analyzeAnswer}, I-04).
 * 저장은 음성 대화가 하고, 판정은 하지 않는다.
 */
public interface AnswerAnalyzer {

    /**
     * @param questionText 어르신이 들은 질문 문장
     * @param audio 녹음 바이트
     * @param mimeType 녹음 형식. 예: {@code audio/webm;codecs=opus}. 없으면 {@code audio/webm}으로 본다
     * @return 전사·분류 결과
     * @throws AiUnavailableException 전사·분류에 실패했을 때
     */
    AnswerAnalysis analyzeAnswer(String questionText, byte[] audio, String mimeType);
}
