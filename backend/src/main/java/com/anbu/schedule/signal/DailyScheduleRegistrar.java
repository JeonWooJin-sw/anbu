package com.anbu.schedule.signal;

import com.anbu.account.api.AccountApi;
import com.anbu.account.api.ElderCallTime;
import com.anbu.account.api.ElderCallTimeChanged;
import java.time.LocalTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 03-spec §4.1 {@code registerSchedule}. 안부 설정 저장이 커밋된 뒤 매일 안부 스케줄을 맞추고,
 * 서버가 뜰 때 안부 시각이 있는 고령자 전체의 매일 스케줄을 다시 맞춘다(local은 재기동하면 예약이 사라지므로).
 * 외부 호출(EventBridge)이 DB 트랜잭션 안에 들지 않게 커밋 뒤에 한다. 실패해도 설정은 저장된 채로 두고 로그만 남긴다
 * (다음 저장이나 다음 기동 때 같은 이름으로 다시 맞춘다).
 */
@Component
class DailyScheduleRegistrar {

    private static final Logger log = LoggerFactory.getLogger(DailyScheduleRegistrar.class);

    private final SignalScheduler scheduler;
    private final AccountApi account;

    DailyScheduleRegistrar(SignalScheduler scheduler, AccountApi account) {
        this.scheduler = scheduler;
        this.account = account;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(ElderCallTimeChanged event) {
        register(event.elderId(), event.callTime());
    }

    @EventListener(ApplicationReadyEvent.class)
    void onStartup() {
        for (ElderCallTime e : account.getCallTimes()) {
            register(e.elderId(), e.callTime());
        }
    }

    private void register(UUID elderId, LocalTime callTime) {
        try {
            scheduler.upsertDaily(elderId, callTime);
        } catch (RuntimeException e) {
            log.error("daily schedule not registered: elderId={}", elderId, e);
        }
    }
}
