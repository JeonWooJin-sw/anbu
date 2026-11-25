package com.anbu.account.api;

import java.time.LocalTime;
import java.util.UUID;

/**
 * 고령자의 매일 안부 시각 ({@link AccountApi#getCallTimes}).
 *
 * @param callTime Asia/Seoul 기준 시각
 */
public record ElderCallTime(UUID elderId, LocalTime callTime) {}
