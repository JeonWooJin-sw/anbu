package com.anbu.dialog.api;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** 끊긴 통화 처리 (NFR-06). 일정·알림이 끊긴 통화 확인 신호를 받았을 때 부른다. */
public interface IdleCallApi {

    /** 진행 중인 통화의 마지막 대답 시각. 대답이 없으면 통화 시작 시각. 진행 중이 아니면 비어 있다. */
    Optional<Instant> findLastActivity(UUID sessionId);

    /**
     * 끊긴 통화를 닫는다. 답한 데까지 판정하고 PARTIAL(모두 답했으면 COMPLETED)로 남긴다.
     * 그 사이 끝난 세션이면 아무것도 하지 않는다.
     */
    void closeIdleCall(UUID elderId, UUID sessionId);
}
