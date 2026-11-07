package com.anbu.elder.question;

import java.util.List;

/**
 * 답변 틀 (공용 상수 AnswerFrame, v4 3.6).
 * 보기 ID는 임시로 여기 두고, packages/catalog/answer-frames.json이 생기면 그 파일을 읽도록 옮긴다.
 */
public enum AnswerFrame {
    THREE_LEVEL(List.of("GOOD", "NEUTRAL", "BAD")),
    YES_NO(List.of("YES", "NO")),
    PAIN_LEVEL(List.of()),
    MEDICATION(List.of()),
    MEDICATION_APPLICABILITY(List.of("YES", "NO")),
    FREE(List.of());

    /** 보호자가 고정 질문에 고를 수 있는 틀 (G-07: 보기 / 자유 대답) */
    public static final List<AnswerFrame> FOR_FIXED_QUESTION = List.of(YES_NO, THREE_LEVEL, FREE);

    private final List<String> optionIds;

    AnswerFrame(List<String> optionIds) {
        this.optionIds = optionIds;
    }

    public List<String> optionIds() { return optionIds; }
}
