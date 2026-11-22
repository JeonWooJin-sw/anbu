package com.anbu.dialog.api;

import com.anbu.common.contract.SessionStatus;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;

/** 일정·알림이 안부 세션을 열고 상태를 확인한다 (03-spec §5.1, I-01, 결정 #38). */
public interface DialogSessions {

    /**
     * 그날 질문 문장·음성을 준비하고 세션을 {@code WAITING}으로 연다. 질문이 준비된 뒤 반환한다.
     * 같은 고령자·같은 안부 시각의 세션이 이미 있으면 새로 만들지 않고 그 세션 ID를 돌려준다.
     *
     * @param elderId 고령자 ID
     * @param scheduledAt 그날 안부 시각 (UTC)
     * @param trigger 정시 안부 / 즉시 안부 시작
     * @return 세션 ID
     */
    UUID openSession(UUID elderId, Instant scheduledAt, SessionTrigger trigger);

    /**
     * @throws NoSuchElementException 없는 세션 ID
     */
    SessionStatus getSessionStatus(UUID sessionId);

    /**
     * {@code WAITING}인 세션을 {@code NO_ANSWER}로 기록한다. 이미 통화가 시작됐거나 끝난 세션이면 아무것도 하지 않는다.
     *
     * @throws NoSuchElementException 없는 세션 ID
     */
    void markNoAnswer(UUID sessionId);
}
