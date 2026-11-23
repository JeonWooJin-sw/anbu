package com.anbu.question.api;

import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;

/**
 * 질문 하나의 문장과 음성.
 *
 * @param no 질문 번호 (1부터)
 * @param category 카테고리
 * @param disease {@code DISEASE} 질문의 지병. 그 밖에는 null
 * @param source 문장 출처
 * @param text 질문 문장
 * @param audio 질문 음성 (mp3). 음성을 만들지 못했으면 null
 */
public record GeneratedQuestion(
        int no, Category category, Disease disease, QuestionSource source, String text, byte[] audio) {
}
