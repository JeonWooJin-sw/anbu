package com.anbu.schedule;

import com.anbu.schedule.api.AlertLogApi;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class AlertLog implements AlertLogApi {

    private final NotificationRepository notifications;

    AlertLog(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Override
    public Set<UUID> sessionsWithAlert(Collection<UUID> sessionIds) {
        return notifications.findSessionIds(sessionIds);
    }
}
