package com.anbu.schedule.signal;

/** 신호 종류 (03-spec §4.1). */
public enum SignalType {
    /** 매일 안부 시각 — 세션을 열고 고령자에게 안부 전화 알림 ({@code onCallTime}) */
    CALL_TIME,
    /** 첫 알림 10분 뒤 응답 확인 — 통화가 시작되지 않았으면 재알림 ({@code onCheckAnswered} 1차). 나중에 받기를 한 세션이면 건너뛴다 */
    CHECK_ANSWERED_1,
    /** 재알림 10분 뒤 응답 확인 — 그래도 시작되지 않았으면 미응답 기록 + 보호자 알림 R-10 ({@code onCheckAnswered} 2차). 나중에 받기를 한 세션이면 건너뛴다 */
    CHECK_ANSWERED_2,
    /** 나중에 받기 30분 뒤 — 통화가 시작되지 않았으면 다시 알림 ({@code postpone}) */
    POSTPONE_REMIND,
    /** 나중에 받기 재알림 10분 뒤 응답 확인(정시 세션만) — 그래도 시작되지 않았으면 미응답 기록 + 보호자 알림 R-10 */
    CHECK_POSTPONED,
    /** 통화 중 대답이 끊겼는지 확인 — 정한 시간 동안 대답이 없으면 답한 데까지 판정하고 통화를 닫는다 (NFR-06) */
    CHECK_CALL_IDLE
}
