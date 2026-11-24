package com.anbu.summary.query;

import com.anbu.summary.query.CheckResultDtos.CheckResultResponse;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 03-spec §8.2 API 15 안부 결과 조회. 이력(16)은 다음 PR. */
@RestController
class CheckResultController {

    private final CheckResultService service;

    CheckResultController(CheckResultService service) {
        this.service = service;
    }

    @GetMapping("/guardian/elders/{elderId}/checks")
    CheckResultResponse get(@PathVariable UUID elderId,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.getCheckResult(elderId, date);
    }
}
