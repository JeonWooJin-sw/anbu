package com.anbu.aiadapter.api;

/** LLM 호출 용도. 용도마다 모델과 시간 제한이 다르다 (02-design §2 외부 AI 모델 배치). */
public enum LlmPurpose {
    /** 질문 문장 일괄 생성 (I-07, {@code gemini-4-hydrogen}) */
    QUESTION,
    /** 대화 요약 (I-09, {@code gemini-4-hydrogen}) */
    SUMMARY,
    /** 전사된 대답 바로잡기·분류 (I-08, {@code gemini-4-hydrogen}). 응답은 {@code {"transcript", "answer", "risk"}} JSON */
    CLASSIFY
}
