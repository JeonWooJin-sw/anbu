package com.anbu.schedule.signal;

import com.anbu.schedule.api.CallWatchApi;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * {@link CallWatchApi} 구현. {@code from + call-idle-limit}에 {@code CHECK_CALL_IDLE}을 예약한다.
 * 대답이 이어지면 다시 예약하므로 이름에 예약 시각을 넣어 겹치지 않게 한다.
 */
@Component
class CallWatch implements CallWatchApi {

    private final SignalScheduler scheduler;
    private final Duration idleLimit;

    CallWatch(SignalScheduler scheduler, @Value("${anbu.schedule.call-idle-limit}") Duration idleLimit) {
        this.scheduler = scheduler;
        this.idleLimit = idleLimit;
    }

    @Override
    public void watchCall(UUID elderId, UUID sessionId, Instant from) {
        Instant at = from.plus(idleLimit);
        scheduler.scheduleOnce("anbu-idle-" + sessionId + "-" + at.getEpochSecond(), at,
                new ScheduleSignal(SignalType.CHECK_CALL_IDLE, elderId, sessionId, at));
    }

    Duration idleLimit() {
        return idleLimit;
    }
}
