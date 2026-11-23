package com.anbu.dialog.turn;

import com.anbu.common.contract.NextAction;
import com.anbu.common.contract.SessionStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** 고령자 음성 대화 API 요청·응답 형식 (03-spec §5.2, openapi.yaml). */
final class ElderSessionDtos {

    private ElderSessionDtos() {
    }

    record CurrentSessionResponse(UUID sessionId, SessionStatus status, Instant scheduledAt, boolean canPostpone) {
    }

    record QuestionPayload(int no, String text, String audio) {
    }

    record NoticePayload(String text, String audio) {
    }

    record StartSessionResponse(int totalQuestions, QuestionPayload question) {
    }

    record SubmitAnswerResponse(NextAction next, NoticePayload notice, QuestionPayload question) {
    }

    record EndSessionRequest(@NotNull Boolean closedByUser) {
    }

    record EndSessionResponse(SessionStatus status, int answeredCount) {
    }
}
