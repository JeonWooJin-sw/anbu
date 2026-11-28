package com.anbu.schedule.api;

import java.time.Instant;
import java.util.UUID;

/**
 * 끊긴 통화 확인 예약 (NFR-06). 음성 대화가 통화를 시작할 때 부른다.
 * {@code from}에서 대답 없이 정한 시간이 지나면 확인 신호가 오고, 그때도 대답이 없으면 통화를 닫는다.
 */
public interface CallWatchApi {

    void watchCall(UUID elderId, UUID sessionId, Instant from);
}
