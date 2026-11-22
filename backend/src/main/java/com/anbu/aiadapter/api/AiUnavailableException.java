package com.anbu.aiadapter.api;

/**
 * 외부 AI 호출이 실패했을 때 던진다 (03-spec §8.3).
 * 받는 쪽 처리: 음성 대화는 503, 질문 생성은 대체 문장.
 */
public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
