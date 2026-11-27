package com.anbu.schedule.api;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/** 보호자 알림 기록 조회 (03-spec §8.2 기간별 이력의 {@code alertSent}). */
public interface AlertLogApi {

    /** 주어진 세션 중 보호자 알림이 한 번이라도 나간 세션. 없으면 빈 집합이다. */
    Set<UUID> sessionsWithAlert(Collection<UUID> sessionIds);
}
