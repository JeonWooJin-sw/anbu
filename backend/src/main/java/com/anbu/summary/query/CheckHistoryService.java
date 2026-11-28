package com.anbu.summary.query;

import com.anbu.account.api.AccountApi;
import com.anbu.common.ApiException;
import com.anbu.common.ErrorCode;
import com.anbu.dialog.api.DayStatus;
import com.anbu.dialog.api.DialogApi;
import com.anbu.schedule.api.AlertLogApi;
import com.anbu.summary.api.SummaryApi;
import com.anbu.summary.query.CheckResultDtos.CheckHistoryResponse;
import com.anbu.summary.query.CheckResultDtos.CheckHistoryResponse.Item;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** 03-spec §8.1 `getCheckHistory`. */
@Service
class CheckHistoryService {

    private final AccountApi account;
    private final DialogApi dialog;
    private final SummaryApi summaryApi;
    private final AlertLogApi alertLog;

    CheckHistoryService(AccountApi account, DialogApi dialog, SummaryApi summaryApi, AlertLogApi alertLog) {
        this.account = account;
        this.dialog = dialog;
        this.summaryApi = summaryApi;
        this.alertLog = alertLog;
    }

    CheckHistoryResponse getCheckHistory(UUID elderId, LocalDate from, LocalDate to) {
        UUID guardianId = account.currentGuardianId();
        if (!account.isGuardianOf(guardianId, elderId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);   // 남의 고령자도 없는 것처럼
        }
        if (from.isAfter(to)) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "from must not be after to");
        }
        List<DayStatus> days = dialog.getDayStatuses(elderId, from, to);
        List<UUID> sessionIds = days.stream().map(DayStatus::sessionId).toList();
        Map<UUID, String> oneLines = summaryApi.getOneLines(sessionIds);
        Set<UUID> alerted = alertLog.sessionsWithAlert(sessionIds);
        return new CheckHistoryResponse(days.stream()
                .map(d -> new Item(d.date(), d.status(), d.result(), oneLines.get(d.sessionId()),
                        alerted.contains(d.sessionId())))
                .toList());
    }
}
