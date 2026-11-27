package com.anbu.schedule.signal;

/** 신호 종류 (03-spec §4.1). */
public enum SignalType {
    /** 매일 안부 시각 — 세션을 열고 고령자에게 안부 전화 알림 ({@code onCallTime}) */
    CALL_TIME
}
