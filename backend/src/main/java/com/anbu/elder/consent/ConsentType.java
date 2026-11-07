package com.anbu.elder.consent;

/**
 * 보호자가 기록하는 동의 · 고지 종류 (v4 6.3 G-03 · G-06).
 * 어르신 본인 동의는 어르신 앱(POST /elder/consents)에서 따로 받는다.
 * TODO(contract): 계약 v1의 공용 상수로 옮긴다.
 */
public enum ConsentType {
    /** G-06 고지 확인: AI 업체 전송 · 녹음 기간 · 역할 테스트 안내 */
    GUARDIAN_NOTICE,
    /** G-03 건강 정보 입력에 대한 별도 동의 */
    HEALTH_INFO
}
