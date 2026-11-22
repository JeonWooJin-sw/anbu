package com.anbu.aiadapter.api;

/** 문장을 음성(mp3)으로 바꾼다 (03-spec §8.3 {@code synthesize}, I-07). */
public interface TtsProvider {

    /**
     * @param text 읽을 문장
     * @param speakingRate 발화 속도 (1.0이 보통, 질문 음성은 0.85)
     * @return mp3 바이트
     * @throws AiUnavailableException 외부 AI 호출이 실패했을 때
     */
    byte[] synthesize(String text, double speakingRate);
}
