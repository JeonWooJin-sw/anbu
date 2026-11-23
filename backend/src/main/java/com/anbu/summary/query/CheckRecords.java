package com.anbu.summary.query;

import com.anbu.common.contract.Category;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 결과 조회에 필요한 그날 대화 기록. 대화 기록은 음성 대화(BE-A)만 쓰므로 `dialog.api`로 읽는다 (#38).
 * `dialog.api`가 생기면 그걸 감싸는 구현으로 바꾼다.
 */
interface CheckRecords {

    /** 그날(Asia/Seoul) 마지막 세션. 즉시 안부 시작으로 여러 개면 마지막 것이 그날 결과다 (02 §5.3). 없으면 비어 있음. */
    Optional<Session> lastSessionOn(UUID elderId, LocalDate date);

    record Session(SessionStatus status, SessionResult result, Instant startedAt, Instant endedAt,
                   String oneLine, String summary, List<Answer> answers) {}

    /** 질문 순서대로. {@code transcript}는 대답 원문(전사). */
    record Answer(int no, Category category, String question, String transcript, QuestionResult result) {}
}
