package com.anbu.schedule.api;

import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import java.util.List;

/**
 * 판정 결과.
 *
 * @param sessionResult `WAITING` · `IN_PROGRESS` · `NO_ANSWER`이거나 답한 질문이 없으면 null
 * @param questions     입력과 같은 순서. 답하지 않은 질문의 {@code result}는 null
 */
public record Judgement(SessionResult sessionResult, List<QuestionJudgement> questions) {

    public record QuestionJudgement(int no, QuestionResult result) {}
}
