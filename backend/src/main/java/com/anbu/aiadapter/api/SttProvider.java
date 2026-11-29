package com.anbu.aiadapter.api;

/** 대답 녹음을 전사한다 (03-spec §8.3 {@code transcribe}, I-08). 분류는 하지 않는다. */
public interface SttProvider {

    /**
     * @param audio 녹음 바이트
     * @param mimeType 녹음 형식
     * @return 전사 문장. 사람 말소리가 없으면 빈 문자열
     * @throws AiUnavailableException 외부 AI 호출이 실패했을 때
     */
    String transcribe(byte[] audio, String mimeType);
}
