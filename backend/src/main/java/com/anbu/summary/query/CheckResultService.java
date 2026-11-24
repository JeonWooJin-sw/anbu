package com.anbu.summary.query;

import com.anbu.account.api.AccountApi;
import com.anbu.common.contract.SessionStatus;
import com.anbu.summary.query.CheckResultDtos.CheckResultResponse;
import com.anbu.summary.query.CheckResultDtos.CheckResultResponse.AnswerView;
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

    private final AccountApi account;
    private final CheckRecords records;

    CheckResultService(AccountApi account, CheckRecords records) {
        this.account = account;
        this.records = records;
    }

    CheckResultResponse getCheckResult(UUID elderId, LocalDate date) {
        UUID guardianId = account.currentGuardianId();
        if (!account.isGuardianOf(guardianId, elderId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);   // 남의 고령자도 없는 것처럼
        }
        return records.lastSessionOn(elderId, date)
                .map(s -> new CheckResultResponse(date, s.status(), s.result(), s.startedAt(),
                        s.startedAt() != null && s.endedAt() != null
                                ? (int) Duration.between(s.startedAt(), s.endedAt()).toSeconds() : null,
                        s.oneLine(), s.summary(),
                        s.answers().stream()
                                .map(a -> new AnswerView(a.category(), a.question(), a.transcript(), a.result(), null))
                                .toList()))
                // 그날 세션이 아직 없으면 안부 전
                .orElseGet(() -> new CheckResultResponse(date, SessionStatus.WAITING, null, null, null,
                        null, null, List.of()));
    }
}
