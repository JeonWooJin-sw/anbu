// 자동 생성 파일. 직접 고치지 말 것.
// 원본: packages/contracts/schemas/common-enums.schema.json
// 다시 만들기: cd backend && ./gradlew generateContractEnums
package com.anbu.common.contract;

/** LLM 응답 분류 (03-spec.md §1.3) */
public enum AnswerClassification {
    POSITIVE,
    NEGATIVE,
    UNCONFIRMED
}
