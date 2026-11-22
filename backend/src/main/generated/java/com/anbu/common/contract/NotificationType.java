// 자동 생성 파일. 직접 고치지 말 것.
// 원본: packages/contracts/schemas/common-enums.schema.json
// 다시 만들기: cd backend && ./gradlew generateContractEnums
package com.anbu.common.contract;

/** 보호자 알림 종류 코드 (03-spec.md §4.1) */
public enum NotificationType {
    NO_ANSWER,
    CAUTION,
    DANGER
}
