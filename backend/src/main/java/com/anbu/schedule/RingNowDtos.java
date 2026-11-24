package com.anbu.schedule;

import com.anbu.common.contract.SessionStatus;
import java.time.Instant;
import java.util.UUID;

/** 03-spec §4.2 API 9 즉시 안부 시작 응답. */
final class RingNowDtos {

    private RingNowDtos() {}

    record RingNowResponse(UUID sessionId, SessionStatus status, Instant scheduledAt) {}
}
