package com.anbu.aiadapter.api;

/** 대답 녹음을 전사하고 분류한다 (03-spec §8.3 {@code transcribeAndClassify}, I-08). */
public interface SttProvider {

    /**
     * @param audio 녹음 바이트
     * @param mimeType 녹음 형식
     * @param question 어르신이 들은 질문 문장
     * @return 전사·분류 결과
     * @throws AiUnavailableException 외부 AI 호출이 실패했을 때
     */
    AnswerAnalysis transcribeAndClassify(byte[] audio, String mimeType, String question);
}
