package com.anbu.schedule.signal;

import com.anbu.account.api.AccountApi;
import com.anbu.common.ApiException;
import com.anbu.common.ErrorCode;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.DialogApi;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 03-spec §4.2 API 10 나중에 받기. 요청 시각 + 30분에 다시 알리도록 예약한다(세션당 1회).
 * 정시 세션은 그 재알림 10분 뒤 확인에서만 미응답을 확정하고, 즉시 안부(ring-now) 세션은 재알림만 한다 ({@link SignalHandler}).
 */
@RestController
class PostponeController {

    private static final String BEARER = "Bearer ";

    private final AccountApi account;
    private final DialogApi dialog;
    private final SessionReminderRepository reminders;
    private final SignalScheduler scheduler;
    private final Clock clock;
    private final Duration postponeDelay;

    PostponeController(AccountApi account, DialogApi dialog, SessionReminderRepository reminders,
                       SignalScheduler scheduler, Clock clock,
                       @Value("${anbu.schedule.postpone-delay}") Duration postponeDelay) {
        this.account = account;
        this.dialog = dialog;
        this.reminders = reminders;
        this.scheduler = scheduler;
        this.clock = clock;
        this.postponeDelay = postponeDelay;
    }

    record PostponeResponse(Instant remindAt) {}

    @PostMapping("/elder/sessions/{sessionId}/postpone")
    PostponeResponse postpone(@RequestHeader(value = "Authorization", required = false) String authorization,
                              @PathVariable UUID sessionId) {
        UUID elderId = resolveElder(authorization);
        if (!dialog.isSessionOf(sessionId, elderId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);   // 남의 세션도 없는 것처럼
        }
        SessionStatus status = dialog.getSessionStatus(sessionId);
        if (status == SessionStatus.COMPLETED || status == SessionStatus.PARTIAL || status == SessionStatus.NO_ANSWER) {
            throw new ApiException(ErrorCode.SESSION_ENDED, "session already ended");
        }
        if (status == SessionStatus.IN_PROGRESS) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "session already started");
        }

        // 초 단위로 맞춰 200의 remindAt과 두 번째 요청 409의 remindAt(DB에서 읽음)이 같게 한다
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant remindAt = now.plus(postponeDelay);
        if (!reminders.recordPostponed(sessionId, now, remindAt)) {
            Instant first = reminders.findRemindAt(sessionId).orElseThrow();
            throw new ApiException(ErrorCode.ALREADY_POSTPONED, "session already postponed", Map.of("remindAt", first));
        }
        try {
            scheduler.scheduleOnce("anbu-postpone-" + sessionId, remindAt,
                    new ScheduleSignal(SignalType.POSTPONE_REMIND, elderId, sessionId, remindAt));
        } catch (RuntimeException e) {
            reminders.clearPostponed(sessionId);   // 기록만 남으면 다시 알림 · 미응답 확정이 멈추므로 되돌리고 실패를 알린다
            throw e;
        }
        return new PostponeResponse(remindAt);
    }

    private UUID resolveElder(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER)) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "authentication required");
        }
        String token = authorization.substring(BEARER.length());
        if (token.isBlank()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "authentication required");
        }
        return account.resolveElder(token);
    }
}
