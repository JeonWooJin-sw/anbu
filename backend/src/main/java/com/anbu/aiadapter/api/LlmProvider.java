package com.anbu.aiadapter.api;

/** 프롬프트로 문장을 만든다 (03-spec §8.3 {@code generateText}, I-07·I-09). */
public interface LlmProvider {

    /**
     * @param purpose 용도. 모델과 시간 제한을 고른다
     * @param prompt 프롬프트
     * @return 모델이 만든 JSON 문자열. 형식과 해석은 호출하는 모듈이 정한다
     * @throws AiUnavailableException 외부 AI 호출이 실패했을 때
     */
    String generateText(LlmPurpose purpose, String prompt);
}
