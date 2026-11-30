package com.anbu.schedule.api;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * 판정 입력 (#38).
 *
 * @param checkDate 안부 날짜 (Asia/Seoul). 누적 알림(R-20~22)에서 지난 기록을 찾을 때 쓴다
 * @param status    판정 시점의 세션 상태
 * @param questions 그날 질문 전체. 아직 답하지 않은 질문은 {@code answer = null}
 */
public record JudgeRequest(UUID sessionId, UUID elderId, LocalDate checkDate, SessionStatus status,
                           List<Question> questions) {

    /**
     * @param disease           `DISEASE` 질문일 때만 값이 있다
     * @param answer            대화 분석 결과. 1회 재질문 뒤의 최종 값. 답하지 않았으면 null
     * @param unconfirmedReason {@code answer}가 {@code UNCONFIRMED}일 때의 사유. 그 외에는 null
     * @param risk              위험 발언 여부
     */
    public record Question(int no, Category category, Disease disease, AnswerClassification answer,
                           UnconfirmedReason unconfirmedReason, boolean risk) {}
}
