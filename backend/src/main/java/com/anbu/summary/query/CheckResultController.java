package com.anbu.summary.query;

import com.anbu.summary.query.CheckResultDtos.CheckHistoryResponse;
import com.anbu.summary.query.CheckResultDtos.CheckResultResponse;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 03-spec §8.2 API 15 안부 결과 조회 · API 16 기간별 안부 이력 조회 · 질문별 판정 틀림 표시. */
@RestController
class CheckResultController {

    private final CheckResultService service;
    private final CheckHistoryService historyService;

    CheckResultController(CheckResultService service, CheckHistoryService historyService) {
        this.service = service;
        this.historyService = historyService;
    }

    @GetMapping("/guardian/elders/{elderId}/checks/history")
    CheckHistoryResponse history(@PathVariable UUID elderId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return historyService.getCheckHistory(elderId, from, to);
    }

    @PutMapping("/guardian/elders/{elderId}/checks/{date}/answers/{questionNo}/wrong-result")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markWrongResult(@PathVariable UUID elderId,
                         @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         @PathVariable int questionNo) {
        service.markWrongResult(elderId, date, questionNo);
    }

    @GetMapping("/guardian/elders/{elderId}/checks")
    CheckResultResponse get(@PathVariable UUID elderId,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.getCheckResult(elderId, date);
    }
}
