package com.anbu.summary.api;

/**
 * 세션 하나의 요약 ({@link SummaryApi#getSummary}).
 *
 * @param oneLine 오늘 상태 한 줄
 * @param summary 고령자 대답으로만 만든 AI 요약
 */
public record Summary(String oneLine, String summary) {}
