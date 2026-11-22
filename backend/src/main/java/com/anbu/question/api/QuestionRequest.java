package com.anbu.question.api;

import com.anbu.common.contract.Disease;
import java.util.List;

/**
 * 질문 생성 입력 (03-spec §6).
 *
 * @param diseases 지병 (등록 순)
 * @param medicationNames 선택 등록된 복약 이름 (등록 순, 없으면 빈 목록)
 * @param customQuestions 보호자가 쓴 직접 질문 문장 (등록 순, 없으면 빈 목록)
 */
public record QuestionRequest(List<Disease> diseases, List<String> medicationNames, List<String> customQuestions) {
}
