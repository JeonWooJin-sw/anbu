package com.anbu.dialog.api;

import com.anbu.common.contract.Category;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * 세션 하나의 기록 ({@link DialogApi#getLastSessionOn}). 03 §8.2 안부 결과 조회에 필요한 값만 담는다.
 *
 * @param result    세션 판정. 판정 전이면 null
 * @param startedAt 통화 시작 전이면 null
 * @param endedAt   통화 종료 전이면 null
 * @param answers   질문 순서대로, 대답한 질문만
 */
public record SessionRecord(UUID sessionId, SessionStatus status, SessionResult result,
                            Instant scheduledAt, Instant startedAt, Instant endedAt, List<Answer> answers) {

    /**
     * @param question          실제로 물은 질문 문장
     * @param transcript        대답 원문 (재질문 뒤 마지막 시도의 전사)
     * @param result            질문별 판정 (judge 결과). 판정 전이면 null
     * @param unconfirmedReason {@code result}가 {@code UNCONFIRMED}일 때의 사유. 그 외에는 null
     * @param recordingKey      대답 녹음 S3 키 (재질문 뒤 마지막 시도). 없으면 null
     * @param audioKey          질문 음성 S3 키. 음성 없이 자막만 보낸 질문이면 null
     */
    public record Answer(int no, Category category, String question, String transcript, QuestionResult result,
                         UnconfirmedReason unconfirmedReason, String recordingKey, String audioKey) {}
}
