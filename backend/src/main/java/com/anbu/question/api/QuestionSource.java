package com.anbu.question.api;

/** 질문 문장 출처 ({@code session_questions.source}). */
public enum QuestionSource {
    /** LLM이 만든 문장 */
    LLM,
    /** 대체 문장 (LLM 실패·시간 제한 초과·빈 문장) */
    FALLBACK,
    /** 보호자가 쓴 직접 질문 */
    CUSTOM
}
