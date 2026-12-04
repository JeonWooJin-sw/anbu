package com.anbu.summary.query;

import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionRecord;
import com.anbu.summary.api.Summary;
import com.anbu.summary.api.SummaryApi;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** {@link DialogApi}로 그날 마지막 세션의 대화 기록을, {@link SummaryApi}로 그 세션의 요약을 읽는다. 요약이 없으면 null. */
@Component
class DialogCheckRecords implements CheckRecords {

    private final DialogApi dialog;
    private final SummaryApi summaryApi;

    DialogCheckRecords(DialogApi dialog, SummaryApi summaryApi) {
        this.dialog = dialog;
        this.summaryApi = summaryApi;
    }

    @Override
    public Optional<Session> lastSessionOn(UUID elderId, LocalDate date) {
        return dialog.getLastSessionOn(elderId, date).map(this::toSession);
    }

    @Override
    public Optional<String> temporaryAudioUrl(String audioKey, Duration validFor) {
        return dialog.getTemporaryAudioUrl(audioKey, validFor);
    }

    private Session toSession(SessionRecord record) {
        Optional<Summary> summary = summaryApi.getSummary(record.sessionId());
        return new Session(
                record.sessionId(),
                record.status(),
                record.result(),
                record.startedAt(),
                record.endedAt(),
                summary.map(Summary::oneLine).orElse(null),
                summary.map(Summary::summary).orElse(null),
                record.answers().stream()
                        .map(a -> new Answer(a.no(), a.category(), a.question(), a.transcript(), a.result(),
                                a.unconfirmedReason(), a.recordingKey(), a.audioKey()))
                        .toList());
    }
}
