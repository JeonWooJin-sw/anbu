package com.anbu.schedule.signal;

import com.anbu.schedule.api.PostponeApi;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** {@link PostponeApi} 구현. 나중에 받기 기록(session_reminders.remind_at)이 있으면 미룬 세션이다. */
@Component
class PostponeRecords implements PostponeApi {

    private final SessionReminderRepository reminders;

    PostponeRecords(SessionReminderRepository reminders) {
        this.reminders = reminders;
    }

    @Override
    public boolean isPostponed(UUID sessionId) {
        return reminders.findRemindAt(sessionId).isPresent();
    }
}
