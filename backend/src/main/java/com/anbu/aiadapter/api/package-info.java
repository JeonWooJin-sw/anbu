/**
 * AI 어댑터 모듈이 다른 모듈에 제공하는 인터페이스와 입출력 타입.
 * {@link SttProvider}(I-08 대화 분석) · {@link LlmProvider}(I-07 질문 생성, I-09 요약) · {@link TtsProvider}(I-07).
 *
 * <p>외부 호출이므로 DB 트랜잭션 밖에서 부른다. 실패하면 {@link AiUnavailableException}을 던진다.
 */
package com.anbu.aiadapter.api;
