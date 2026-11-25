package com.anbu.schedule.signal;

import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * 로컬 · 테스트용 예약 ({@code anbu.schedule.provider=local}, 기본값). 프로세스 안 타이머라 서버를 다시 띄우면 예약이 사라진다.
 * 시각 계산은 주입한 Clock으로 한다.
 */
@Component
@ConditionalOnProperty(name = "anbu.schedule.provider", havingValue = "local", matchIfMissing = true)
class LocalSignalScheduler implements SignalScheduler {

    private static final Logger log = LoggerFactory.getLogger(LocalSignalScheduler.class);
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final SignalHandler handler;
    private final Clock clock;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final Map<String, ScheduledFuture<?>> scheduled = new ConcurrentHashMap<>();

    // SignalHandler도 이 스케줄러로 응답 확인을 예약하므로 서로 물린다. 처음 신호를 처리할 때 가져온다
    LocalSignalScheduler(@Lazy SignalHandler handler, Clock clock) {
        this.handler = handler;
        this.clock = clock;
    }

    // 설정 저장(호출 스레드)과 다음 날 예약(타이머 스레드)이 겹쳐도 예약이 하나만 남게 한다
    @Override
    public synchronized void upsertDaily(UUID elderId, LocalTime callTime) {
        String name = "anbu-call-" + elderId;
        Instant at = nextOccurrence(callTime);
        ScheduledFuture<?> previous = scheduled.put(name, executor.schedule(() -> {
            upsertDaily(elderId, callTime);   // 다음 날 것을 먼저 걸어 둔다
            run(new ScheduleSignal(SignalType.CALL_TIME, elderId, null, at));
        }, delayUntil(at), TimeUnit.MILLISECONDS));
        if (previous != null) {
            previous.cancel(false);
        }
    }

    @Override
    public void scheduleOnce(String name, Instant at, ScheduleSignal signal) {
        scheduled.computeIfAbsent(name, n -> executor.schedule(() -> {
            scheduled.remove(n);
            run(signal);
        }, delayUntil(at), TimeUnit.MILLISECONDS));
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    /** callTime(Asia/Seoul)의 다음 시각. 지금과 같거나 지났으면 내일. */
    private Instant nextOccurrence(LocalTime callTime) {
        ZonedDateTime now = ZonedDateTime.now(clock.withZone(SEOUL));
        ZonedDateTime next = now.with(callTime).withSecond(0).withNano(0);
        if (!next.isAfter(now)) {
            next = next.plusDays(1);
        }
        return next.toInstant();
    }

    private long delayUntil(Instant at) {
        return Math.max(0, Duration.between(clock.instant(), at).toMillis());
    }

    private void run(ScheduleSignal signal) {
        try {
            handler.handle(signal);
        } catch (RuntimeException e) {
            log.error("signal failed: type={} elderId={} sessionId={}",
                    signal.type(), signal.elderId(), signal.sessionId(), e);
        }
    }
}
