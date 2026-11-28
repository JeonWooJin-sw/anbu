package com.anbu.schedule.signal;

import com.anbu.account.api.AccountApi;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.IdleCallApi;
import com.anbu.dialog.api.SessionRecord;
import com.anbu.dialog.api.SessionTrigger;
import com.anbu.schedule.GuardianAlerts;
import com.anbu.schedule.push.PushSender;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 예약 시각에 들어온 신호를 처리한다 (03-spec §4.1). 두 예약 구현이 같이 쓴다.
 * 같은 신호가 두 번 와도 세션은 하나만 열리고 알림은 한 번만 간다(세션 · session_reminders · notifications 기록으로 거른다).
 * 이미 시작했거나 끝난 세션에는 아무것도 하지 않는다 (02-design §4.2).
 */
@Component
public class SignalHandler {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final String NO_ANSWER_RULE = "R-10";

    private final DialogApi dialog;
    private final IdleCallApi idleCalls;
    private final AccountApi account;
    private final PushSender push;
    private final GuardianAlerts alerts;
    private final SessionReminderRepository reminders;
    private final SignalScheduler scheduler;
    private final CallWatch callWatch;
    private final Clock clock;
    private final Duration checkDelay;

    SignalHandler(DialogApi dialog, IdleCallApi idleCalls, AccountApi account, PushSender push, GuardianAlerts alerts,
                  SessionReminderRepository reminders, SignalScheduler scheduler, CallWatch callWatch, Clock clock,
                  @Value("${anbu.schedule.check-delay}") Duration checkDelay) {
        this.dialog = dialog;
        this.idleCalls = idleCalls;
        this.account = account;
        this.push = push;
        this.alerts = alerts;
        this.reminders = reminders;
        this.scheduler = scheduler;
        this.callWatch = callWatch;
        this.clock = clock;
        this.checkDelay = checkDelay;
    }

    public void handle(ScheduleSignal signal) {
        switch (signal.type()) {
            case CALL_TIME -> onCallTime(signal.elderId(), signal.scheduledAt());
            case CHECK_ANSWERED_1 -> onCheckAnswered1(signal);
            case CHECK_ANSWERED_2 -> onCheckAnswered2(signal);
            case POSTPONE_REMIND -> onPostponeRemind(signal);
            case CHECK_POSTPONED -> confirmNoAnswer(signal);
            case CHECK_CALL_IDLE -> onCheckCallIdle(signal);
        }
    }

    /**
     * 통화 중 마지막 대답 뒤로 정한 시간이 지났으면 통화를 닫는다(답한 데까지 부분 완료).
     * 그 사이 대답이 이어졌으면 마지막 대답 시각부터 다시 예약한다. 이미 끝난 통화면 아무것도 하지 않는다.
     */
    private void onCheckCallIdle(ScheduleSignal signal) {
        Optional<Instant> lastActivity = idleCalls.findLastActivity(signal.sessionId());
        if (lastActivity.isEmpty()) {
            return;
        }
        if (clock.instant().isBefore(lastActivity.get().plus(callWatch.idleLimit()))) {
            callWatch.watchCall(signal.elderId(), signal.sessionId(), lastActivity.get());
            return;
        }
        idleCalls.closeIdleCall(signal.elderId(), signal.sessionId());
    }

    /**
     * 기기를 연결한 고령자만 정시 세션을 열고(그날 질문이 준비된다), 첫 알림 기록을 처음 남긴 경우에만
     * 1차 응답 확인을 예약하고 안부 전화 알림을 보낸다.
     */
    private void onCallTime(UUID elderId, Instant scheduledAt) {
        if (!account.isDeviceLinked(elderId)) {
            return;
        }
        UUID sessionId = dialog.openSession(elderId, scheduledAt, SessionTrigger.SCHEDULED);
        if (dialog.getSessionStatus(sessionId) != SessionStatus.WAITING) {
            return;
        }
        if (!reminders.recordNotified(sessionId, clock.instant())) {
            return;
        }
        scheduleCheck(SignalType.CHECK_ANSWERED_1, 1, elderId, sessionId, scheduledAt.plus(checkDelay));
        push.sendElderCall(elderId, sessionId);
    }

    /**
     * 아직 통화를 시작하지 않았으면 한 번 더 알리고 2차 응답 확인을 예약한다. 재알림은 세션당 한 번.
     * 나중에 받기를 한 세션이면 그쪽 재알림(POSTPONE_REMIND)이 대신하므로 건너뛴다.
     */
    private void onCheckAnswered1(ScheduleSignal signal) {
        if (dialog.getSessionStatus(signal.sessionId()) != SessionStatus.WAITING) {
            return;
        }
        if (reminders.findRemindAt(signal.sessionId()).isPresent()) {
            return;
        }
        if (!reminders.recordReminded(signal.sessionId(), clock.instant())) {
            return;
        }
        scheduleCheck(SignalType.CHECK_ANSWERED_2, 2, signal.elderId(), signal.sessionId(),
                signal.scheduledAt().plus(checkDelay));
        push.sendElderCall(signal.elderId(), signal.sessionId());
    }

    /**
     * 나중에 받기를 한 세션이면 건너뛴다. 미응답 확정은 나중에 받기 재알림 뒤 확인(CHECK_POSTPONED)에서만 한다.
     */
    private void onCheckAnswered2(ScheduleSignal signal) {
        if (reminders.findRemindAt(signal.sessionId()).isPresent()) {
            return;
        }
        confirmNoAnswer(signal);
    }

    /**
     * 나중에 받기 시각에 아직 통화를 시작하지 않았으면 다시 알린다. 이 재알림은 세션당 한 번.
     * 정시 세션만 그 뒤 응답 확인(미응답 확정 · R-10)을 예약한다. 정시 첫 알림 기록이 없는 즉시 안부(ring-now) 세션은 재알림만 한다.
     */
    private void onPostponeRemind(ScheduleSignal signal) {
        if (dialog.getSessionStatus(signal.sessionId()) != SessionStatus.WAITING) {
            return;
        }
        if (!reminders.recordPostponeReminded(signal.sessionId(), clock.instant())) {
            return;
        }
        if (reminders.isNotified(signal.sessionId())) {
            scheduleCheck(SignalType.CHECK_POSTPONED, 3, signal.elderId(), signal.sessionId(),
                    signal.scheduledAt().plus(checkDelay));
        }
        push.sendElderCall(signal.elderId(), signal.sessionId());
    }

    /**
     * 아직 통화를 시작하지 않았으면 미응답으로 기록하고 보호자에게 R-10을 보낸다.
     * 미응답이 기록된 세션만 보낸다(그 사이 통화를 시작했으면 보내지 않는다). 같은 알림은 한 번만 간다.
     */
    private void confirmNoAnswer(ScheduleSignal signal) {
        dialog.markNoAnswer(signal.sessionId());   // WAITING일 때만 바뀐다
        SessionRecord session = dialog.getSession(signal.sessionId()).orElseThrow();
        if (session.status() != SessionStatus.NO_ANSWER) {
            return;
        }
        ZonedDateTime callTime = session.scheduledAt().atZone(SEOUL);
        alerts.send(NO_ANSWER_RULE, null, signal.elderId(), signal.sessionId(), callTime.toLocalDate(),
                Map.of("time", hourMinute(callTime)));
    }

    private void scheduleCheck(SignalType type, int no, UUID elderId, UUID sessionId, Instant at) {
        scheduler.scheduleOnce("anbu-check-" + sessionId + "-" + no, at, new ScheduleSignal(type, elderId, sessionId, at));
    }

    /** R-10 {time}: "9시", "9시 30분" (Asia/Seoul). */
    private static String hourMinute(ZonedDateTime t) {
        return t.getMinute() == 0 ? t.getHour() + "시" : t.getHour() + "시 " + t.getMinute() + "분";
    }
}
