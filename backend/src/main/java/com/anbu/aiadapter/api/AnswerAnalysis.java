package com.anbu.aiadapter.api;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.UnconfirmedReason;

/**
 * 대답 녹음 한 건의 전사·분류 결과 (03-spec §7 분석 결과 형식).
 *
 * @param transcript        전사 텍스트. 알아듣지 못하면 빈 문자열
 * @param answer            상태 좋음·나쁨·판단 어려움
 * @param risk              위험 발언 여부
 * @param unconfirmedReason {@code answer}가 {@code UNCONFIRMED}일 때의 사유(모호함 vs 인식 실패). 그 외에는 null
 */
public record AnswerAnalysis(String transcript, AnswerClassification answer, boolean risk,
                             UnconfirmedReason unconfirmedReason) {
}
