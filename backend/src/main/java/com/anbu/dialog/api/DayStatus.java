package com.anbu.dialog.api;

import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import java.time.LocalDate;
import java.util.UUID;

/**
 * 하루치 안부 상태 ({@link DialogApi#getDayStatuses}).
 *
 * @param sessionId 그날 마지막 세션
 * @param result    세션 판정. 판정 전이면 null
 */
public record DayStatus(LocalDate date, UUID sessionId, SessionStatus status, SessionResult result) {}
