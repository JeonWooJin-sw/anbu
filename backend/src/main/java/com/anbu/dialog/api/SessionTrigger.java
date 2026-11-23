package com.anbu.dialog.api;

/** 세션을 연 방식 (`sessions.trigger`). KPI 집계에서 즉시 안부 시작을 뺄 때 쓴다 (04 §5.3). */
public enum SessionTrigger {
    /** 정시 스케줄 */
    SCHEDULED,
    /** 보호자의 "지금 안부 보내기" (시연·테스트용) */
    RING_NOW
}
