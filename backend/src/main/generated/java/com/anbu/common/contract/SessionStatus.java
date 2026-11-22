// 자동 생성 파일. 직접 고치지 말 것.
// 원본: packages/contracts/schemas/common-enums.schema.json
// 다시 만들기: cd backend && ./gradlew generateContractEnums
package com.anbu.common.contract;

/** 세션 진행 상태 (03-spec.md §1.3) */
public enum SessionStatus {
    WAITING,
    IN_PROGRESS,
    COMPLETED,
    PARTIAL,
    NO_ANSWER
}
