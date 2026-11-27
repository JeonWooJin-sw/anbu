package com.anbu.account.api;

import java.time.LocalTime;
import java.util.UUID;

/**
 * 안부 설정 저장으로 안부 시각이 정해졌거나 바뀌었다는 이벤트. 저장이 커밋된 뒤 일정·알림이 받아 매일 스케줄을 맞춘다
 * (03-spec §4.1 {@code registerSchedule}).
 *
 * @param callTime Asia/Seoul 기준 시각
 */
public record ElderCallTimeChanged(UUID elderId, LocalTime callTime) {}
