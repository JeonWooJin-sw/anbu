package com.anbu.question.api;

import java.util.List;

/**
 * 그날 질문 전체의 문장과 음성을 한 번에 만든다 (03-spec §6 {@code generateQuestions}, I-03).
 * 저장은 음성 대화가 한다.
 */
public interface QuestionGenerator {

    /**
     * 순서는 03-spec §2를 따른다: SLEEP → MEAL → PAIN → MEDICATION → MOOD → MEMORY → DISEASE(등록 순) → CUSTOM(등록 순).
     * 문장을 만들지 못한 질문은 대체 문장을, 음성을 만들지 못한 질문은 {@code audio = null}을 돌려준다. 예외를 던지지 않는다.
     *
     * @param request 질문 구성에 필요한 고령자 정보와 직접 질문
     * @return 번호 순서의 질문 목록
     */
    List<GeneratedQuestion> generateQuestions(QuestionRequest request);
}
