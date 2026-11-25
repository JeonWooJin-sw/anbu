package com.anbu.schedule.signal;

import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionTrigger;
import com.anbu.schedule.push.PushSender;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * 예약 시각에 들어온 신호를 처리한다 (03-spec §4.1). 두 예약 구현이 같이 쓴다.
 * 같은 신호가 두 번 와도 같은 세션으로 처리하고, 이미 시작했거나 끝난 세션에는 아무것도 하지 않는다 (02-design §4.2).
 */
@Component
public class SignalHandler {

    private final DialogApi dialog;
    private final PushSender push;

    SignalHandler(DialogApi dialog, PushSender push) {
        this.dialog = dialog;
        this.push = push;
    }

    public void handle(ScheduleSignal signal) {
        switch (signal.type()) {
            case CALL_TIME -> onCallTime(signal.elderId(), signal.scheduledAt());
        }
    }

    /** 정시 세션을 열고(그날 질문이 준비된다) 고령자에게 안부 전화 알림을 보낸다. */
    private void onCallTime(UUID elderId, Instant scheduledAt) {
        UUID sessionId = dialog.openSession(elderId, scheduledAt, SessionTrigger.SCHEDULED);
        if (dialog.getSessionStatus(sessionId) != SessionStatus.WAITING) {
            return;
        }
        push.sendElderCall(elderId, sessionId);
    }
}
