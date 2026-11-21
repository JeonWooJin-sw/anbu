/**
 * AI 어댑터 (담당: BE-A). 외부 STT·LLM·TTS 호출 단일 창구 (03-spec §8.3). 다른 모듈은 api 패키지만 사용한다.
 *
 * <p>구현은 {@code anbu.ai.provider}로 고른다: fake(기본값, fake 패키지) · google(google 패키지).
 * 모든 외부 호출은 시간 제한 · 재시도 1회 · 하루 호출 한도({@link AiCallLimiter})를 거친다.
 */
package com.anbu.aiadapter;
