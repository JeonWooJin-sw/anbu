package com.anbu.summary.query;

import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionRecord;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** {@link DialogApi}로 그날 마지막 세션의 대화 기록을 읽는다. 요약(oneLine · summary)은 요약 생성 PR 전까지 null. */
@Component
class DialogCheckRecords implements CheckRecords {

    private final DialogApi dialog;

    DialogCheckRecords(DialogApi dialog) {
        this.dialog = dialog;
    }

    @Override
    public Optional<Session> lastSessionOn(UUID elderId, LocalDate date) {
        return dialog.getLastSessionOn(elderId, date).map(DialogCheckRecords::toSession);
    }

    private static Session toSession(SessionRecord record) {
        return new Session(
                record.status(),
                record.result(),
                record.startedAt(),
                record.endedAt(),
                null,
                null,
                record.answers().stream()
                        .map(a -> new Answer(a.no(), a.category(), a.question(), a.transcript(), a.result()))
                        .toList());
    }
}
