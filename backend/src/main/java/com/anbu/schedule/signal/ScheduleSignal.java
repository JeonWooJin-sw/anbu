package com.anbu.schedule.signal;

import java.time.Instant;
import java.util.UUID;

/**
 * 예약 시각에 들어오는 신호. 큐 메시지 본문은 이 record의 JSON이다 (package-info).
 *
 * @param sessionId 세션에 대한 신호일 때만. {@code CALL_TIME}은 null
 * @param scheduledAt 예약된 시각 (UTC)
 */
public record ScheduleSignal(SignalType type, UUID elderId, UUID sessionId, Instant scheduledAt) {}
