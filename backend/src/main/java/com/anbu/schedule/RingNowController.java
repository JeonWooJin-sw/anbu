package com.anbu.schedule;

import com.anbu.account.api.AccountApi;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionTrigger;
import com.anbu.schedule.RingNowDtos.RingNowResponse;
import com.anbu.schedule.push.PushSender;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 03-spec §4.2 API 9 즉시 안부 시작 (시연 · 테스트용).
 * 지금 시각으로 세션을 열고 고령자 기기에 안부 전화 웹 푸시를 보낸다.
 */
@RestController
class RingNowController {

    private final AccountApi account;
    private final DialogApi dialog;
    private final Clock clock;
    private final PushSender push;

    RingNowController(AccountApi account, DialogApi dialog, Clock clock, PushSender push) {
        this.account = account;
        this.dialog = dialog;
        this.clock = clock;
        this.push = push;
    }

    @PostMapping("/guardian/elders/{elderId}/sessions/ring-now")
    @ResponseStatus(HttpStatus.CREATED)
    RingNowResponse ringNow(@PathVariable UUID elderId) {
        if (!account.isGuardianOf(account.currentGuardianId(), elderId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);   // 남의 고령자도 없는 것처럼
        }
        Instant scheduledAt = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        UUID sessionId = dialog.openSession(elderId, scheduledAt, SessionTrigger.RING_NOW);
        push.sendElderCall(elderId, sessionId);   // 실패해도 세션은 열린 채로 응답한다
        return new RingNowResponse(sessionId, dialog.getSessionStatus(sessionId), scheduledAt);
    }
}
