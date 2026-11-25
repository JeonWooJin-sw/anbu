package com.anbu.schedule.signal;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

/** 신호 예약. 예약 시각이 되면 신호가 {@link SignalHandler#handle}로 들어온다 (package-info). */
public interface SignalScheduler {

    /**
     * 고령자의 매일 안부 신호({@code CALL_TIME})를 {@code callTime}(Asia/Seoul)에 맞춘다.
     * 이름은 {@code anbu-call-{elderId}}이고, 이미 있으면 시각만 바꾼다.
     */
    void upsertDaily(UUID elderId, LocalTime callTime);

    /** {@code at}에 신호를 한 번 보낸다. 같은 {@code name}이 이미 예약돼 있으면 아무것도 하지 않는다. */
    void scheduleOnce(String name, Instant at, ScheduleSignal signal);
}
