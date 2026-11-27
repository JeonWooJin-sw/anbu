package com.anbu.summary.api;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** 대화 요약 생성이 다른 모듈에 내주는 기능 (03-spec §8.1, I-05). */
public interface SummaryApi {

    /**
     * 세션의 질문·대답 기록으로 오늘 상태 한 줄과 AI 요약을 만들어(I-09) 저장한다.
     * 비동기로 실행되어 바로 돌아온다. 실패하면 아무것도 저장하지 않는다.
     */
    void summarize(UUID sessionId);

    /** 저장된 요약. 아직 없거나 생성에 실패했으면 비어 있다. */
    Optional<Summary> getSummary(UUID sessionId);

    /** 세션들의 오늘 상태 한 줄을 한 번에 읽는다. 요약이 없는 세션은 키가 없다. */
    Map<UUID, String> getOneLines(Collection<UUID> sessionIds);
}
