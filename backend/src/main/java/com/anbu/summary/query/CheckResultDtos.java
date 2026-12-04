package com.anbu.summary.query;

import com.anbu.common.contract.Category;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** 03-spec §8.2 안부 결과 조회. */
final class CheckResultDtos {

    private CheckResultDtos() {}

    /** 안부 결과 조회 응답 (openapi `CheckResult`). */
    record CheckResultResponse(LocalDate date, SessionStatus status, SessionResult result, Instant startedAt,
                               Integer durationSec, String oneLine, String summary, List<AnswerView> answers) {

        /** {@code audioUrl}은 대답 녹음, {@code questionAudioUrl}은 질문 음성의 임시 URL. 없거나 48시간이 지났으면 null. */
        record AnswerView(int questionNo, Category category, String question, String answer, QuestionResult result,
                          UnconfirmedReason unconfirmedReason, String audioUrl, String questionAudioUrl) {}
    }

    /** 기간별 안부 이력 조회 응답 (openapi `getCheckHistory`). 세션이 있는 날만 날짜 오름차순으로 담는다. */
    record CheckHistoryResponse(List<Item> items) {

        record Item(LocalDate date, SessionStatus status, SessionResult result, String oneLine, boolean alertSent) {}
    }
}
