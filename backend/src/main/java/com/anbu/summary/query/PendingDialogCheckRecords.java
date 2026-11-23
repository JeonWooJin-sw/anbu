package com.anbu.summary.query;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * TODO(dialog.api 연결): 음성 대화의 대화 기록 조회가 생기면 그걸 부르는 구현으로 바꾼다.
 * 그 전까지는 세션이 없는 것으로 응답한다 (status WAITING).
 */
@Component
class PendingDialogCheckRecords implements CheckRecords {

    @Override
    public Optional<Session> lastSessionOn(UUID elderId, LocalDate date) {
        return Optional.empty();
    }
}
