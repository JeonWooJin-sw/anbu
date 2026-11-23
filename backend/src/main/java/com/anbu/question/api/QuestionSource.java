package com.anbu.question.api;

/** 질문 문장 출처 ({@code session_questions.source}). */
public enum QuestionSource {
    /** LLM이 만든 문장 */
    LLM,
    /** 대체 문장 (LLM 실패·8초 초과·문장 규칙 위반) */
    FALLBACK,
    /** 보호자가 쓴 직접 질문 */
    CUSTOM
}
