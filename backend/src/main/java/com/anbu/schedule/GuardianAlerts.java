package com.anbu.schedule;

import com.anbu.account.api.AccountApi;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.NotificationType;
import com.anbu.schedule.push.PushSender;
import com.anbu.schedule.push.PushSender.GuardianAlertPayload;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * 보호자 알림 (03-spec §4.1 · §4.2 · §4.3). 기록(notifications)을 먼저 남기고, 이미 같은 알림이 있으면 보내지 않는다.
 * 문구는 rules.yaml alerts를 채운 문장이다. 푸시는 DB 트랜잭션 밖에서 보낸다(이 클래스는 트랜잭션을 잡지 않는다).
 */
@Component
public class GuardianAlerts {

    /** 알림 이름 (계약 GuardianAlertPushPayload.title, 03 §4.2 표). */
    private static final Map<NotificationType, String> TITLES = Map.of(
            NotificationType.DANGER, "안전 확인",
            NotificationType.NO_ANSWER, "미응답",
            NotificationType.CAUTION, "주의");

    private final AlertRules rules;
    private final NotificationRepository notifications;
    private final AccountApi account;
    private final PushSender push;
    private final Clock clock;

    GuardianAlerts(NotificationRepository notifications, AccountApi account, PushSender push, Clock clock) {
        this.rules = AlertRules.load();
        this.notifications = notifications;
        this.account = account;
        this.push = push;
        this.clock = clock;
    }

    /**
     * 고령자의 담당 보호자에게 알림을 보낸다. 같은 세션 · 규칙 · 카테고리 알림은 한 번만 간다.
     *
     * @param rule     rules.yaml alerts id (예: {@code R-10})
     * @param category 카테고리 알림(R-20~22)이 아니면 null
     * @param date     안부 날짜 (Asia/Seoul)
     * @param values   문구 자리표시 값. 예: {@code {"time": "9시"}} → "{time}"을 채운다
     */
    public void send(String rule, Category category, UUID elderId, UUID sessionId, LocalDate date,
                     Map<String, String> values) {
        AlertRules.Alert alert = rules.get(rule);
        String body = alert.message();
        for (Map.Entry<String, String> v : values.entrySet()) {
            body = body.replace("{" + v.getKey() + "}", v.getValue());
        }
        UUID guardianId = account.getGuardianId(elderId);
        if (!notifications.insertIfAbsent(sessionId, elderId, alert.type(), rule, category, body, clock.instant())) {
            return;
        }
        push.sendGuardianAlert(guardianId, new GuardianAlertPayload(
                TITLES.get(alert.type()), body, alert.type(), elderId, date.toString(), "/guardian/result/" + date));
    }
}
