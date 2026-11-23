package com.anbu.account.api;

import com.anbu.common.contract.Disease;
import java.util.List;
import java.util.UUID;

/**
 * 질문 구성용 고령자 설정 (I-02).
 *
 * @param diseases        지병, 1~3개
 * @param medications     복약 이름. 등록 안 했으면 빈 목록 (복약 질문 문장에 씀)
 * @param customQuestions 직접 질문, 0~5개. 보호자가 쓴 문장 그대로 묻는다
 */
public record ElderSettings(UUID elderId, List<Disease> diseases, List<String> medications,
                            List<String> customQuestions) {}
