package com.anbu.summary.query;

import com.anbu.account.api.AccountApi;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.summary.query.CheckResultDtos.CheckResultResponse;
import com.anbu.summary.query.CheckResultDtos.CheckResultResponse.AnswerView;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** 03-spec §8.1 `getCheckResult`. */
@Service
class CheckResultService {

    /** 음성은 통화 종료 48시간 뒤에 지운다 (02-design §5.3, NFR-12). 그 뒤에는 주소를 주지 않는다. */
    private static final Duration AUDIO_RETENTION = Duration.ofHours(48);
    /** 음성 임시 주소가 유효한 시간. */
    private static final Duration URL_VALID_FOR = Duration.ofMinutes(15);

    private final AccountApi account;
    private final CheckRecords records;
    private final CheckOpens opens;
    private final WrongResultMarks wrongResults;
    private final Clock clock;

    CheckResultService(AccountApi account, CheckRecords records, CheckOpens opens, WrongResultMarks wrongResults,
                       Clock clock) {
        this.account = account;
        this.records = records;
        this.opens = opens;
        this.wrongResults = wrongResults;
        this.clock = clock;
    }

    CheckResultResponse getCheckResult(UUID elderId, LocalDate date) {
        UUID guardianId = account.currentGuardianId();
        if (!account.isGuardianOf(guardianId, elderId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);   // 남의 고령자도 없는 것처럼
        }
        return records.lastSessionOn(elderId, date)
                .map(s -> {
                    // 고령자가 대답을 마친 세션이면 보호자가 결과를 연 시각을 남긴다 (KPI 당일 결과 확인 비율)
                    if (s.status() == SessionStatus.COMPLETED || s.status() == SessionStatus.PARTIAL) {
                        opens.record(s.sessionId());
                    }
                    boolean audioExpired = s.endedAt() != null
                            && clock.instant().isAfter(s.endedAt().plus(AUDIO_RETENTION));
                    return new CheckResultResponse(date, s.status(), s.result(), s.startedAt(),
                            s.startedAt() != null && s.endedAt() != null
                                    ? (int) Duration.between(s.startedAt(), s.endedAt()).toSeconds() : null,
                            s.oneLine(), s.summary(),
                            s.answers().stream()
                                    .map(a -> new AnswerView(a.no(), a.category(), a.question(), a.transcript(), a.result(),
                                            a.result() == QuestionResult.UNCONFIRMED ? a.unconfirmedReason() : null,
                                            audioUrl(a.recordingKey(), audioExpired),
                                            audioUrl(a.audioKey(), audioExpired)))
                                    .toList());
                })
                // 그날 세션이 아직 없으면 안부 전
                .orElseGet(() -> new CheckResultResponse(date, SessionStatus.WAITING, null, null, null,
                        null, null, List.of()));
    }

    /** 그날 마지막 세션의 질문 하나에 판정 틀림 표시를 남긴다. 그날 세션이나 그 질문이 없으면 404. */
    void markWrongResult(UUID elderId, LocalDate date, int questionNo) {
        CheckRecords.Session session = records.lastSessionOn(elderId, date)
                .filter(s -> s.answers().stream().anyMatch(a -> a.no() == questionNo))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        wrongResults.mark(session.sessionId(), questionNo);
    }

    private String audioUrl(String key, boolean expired) {
        return expired ? null : records.temporaryAudioUrl(key, URL_VALID_FOR).orElse(null);
    }
}
