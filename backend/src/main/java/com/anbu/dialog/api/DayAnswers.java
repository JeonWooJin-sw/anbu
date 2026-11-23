package com.anbu.dialog.api;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.common.contract.SessionStatus;
import java.time.LocalDate;
import java.util.List;

/**
 * 하루치 대답 분류 ({@link DialogApi#getRecentAnswers}).
 *
 * @param status  그날 마지막 세션의 상태. `NO_ANSWER`인 날은 {@code answers}가 비어 있다
 * @param answers 질문 순서대로. 묻지 못한 질문은 없다
 */
public record DayAnswers(LocalDate date, SessionStatus status, List<Answer> answers) {

    /**
     * @param disease `DISEASE` 질문일 때만 값이 있다
     * @param answer  재질문 뒤 최종 분류
     */
    public record Answer(Category category, Disease disease, AnswerClassification answer) {}
}
