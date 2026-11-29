// 자동 생성 파일. 직접 고치지 말 것.
// 원본: packages/contracts/schemas/common-enums.schema.json
// 다시 만들기: cd backend && ./gradlew generateContractEnums
package com.anbu.common.contract;

/** UNCONFIRMED 사유 — 응답이 모호함(AMBIGUOUS) vs 음성·인식 실패(UNRECOGNIZED) */
public enum UnconfirmedReason {
    AMBIGUOUS,
    UNRECOGNIZED
}
