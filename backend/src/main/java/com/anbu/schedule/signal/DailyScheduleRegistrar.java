package com.anbu.schedule.signal;

import com.anbu.account.api.ElderCallTimeChanged;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 03-spec §4.1 {@code registerSchedule}. 안부 설정 저장이 커밋된 뒤 매일 안부 스케줄을 맞춘다.
 * 외부 호출(EventBridge)이 DB 트랜잭션 안에 들지 않게 커밋 뒤에 한다. 실패해도 설정은 저장된 채로 두고 로그만 남긴다
 * (다음 저장 때 같은 이름으로 다시 맞춘다).
 */
@Component
class DailyScheduleRegistrar {

    private static final Logger log = LoggerFactory.getLogger(DailyScheduleRegistrar.class);

    private final SignalScheduler scheduler;

    DailyScheduleRegistrar(SignalScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(ElderCallTimeChanged event) {
        try {
            scheduler.upsertDaily(event.elderId(), event.callTime());
        } catch (RuntimeException e) {
            log.error("daily schedule not registered: elderId={}", event.elderId(), e);
        }
    }
}
