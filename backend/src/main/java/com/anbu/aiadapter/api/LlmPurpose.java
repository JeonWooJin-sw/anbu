package com.anbu.aiadapter.api;

/** LLM 호출 용도. 용도마다 모델과 시간 제한이 다르다 (02-design §2 외부 AI 모델 배치). */
public enum LlmPurpose {
    /** 질문 문장 일괄 생성 (I-07, {@code gemini-3.5-flash-lite}) */
    QUESTION,
    /** 대화 요약 (I-09, {@code gemini-3.8-flash}) */
    SUMMARY,
    /** 전사된 대답 바로잡기·분류 (I-08, {@code gemini-3.5-flash-lite}). 응답은 {@code {"transcript", "answer", "risk"}} JSON */
    CLASSIFY
}
