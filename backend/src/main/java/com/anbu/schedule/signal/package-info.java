/**
 * 안부 신호 예약과 처리 (02-design §4.2, 03-spec §4.1).
 *
 * <p>{@link com.anbu.schedule.signal.SignalScheduler}가 신호를 예약하고, 예약 시각이 되면 신호가
 * {@link com.anbu.schedule.signal.SignalHandler#handle}로 들어온다. 구현은 설정 {@code anbu.schedule.provider}로 고른다.
 * <ul>
 *   <li>{@code local}(기본값): {@link com.anbu.schedule.signal.LocalSignalScheduler}. 프로세스 안 타이머라
 *       서버를 다시 띄우면 예약이 사라진다. 로컬 · 테스트용.</li>
 *   <li>{@code aws}: 배포 환경용(인프라 담당, #91). EventBridge Scheduler가 SQS로 신호를 넣고, 큐를 받아
 *       {@code SignalHandler#handle}을 부른다. 처리에 실패하면 메시지를 지우지 않는다.</li>
 * </ul>
 *
 * <p><b>신호 형식</b> — 큐 메시지 본문은 {@link com.anbu.schedule.signal.ScheduleSignal}의 JSON이다.
 * <pre>{@code
 * { "type": "CALL_TIME", "elderId": "7c2d…", "sessionId": null, "scheduledAt": "2026-11-26T00:00:00Z" }
 * }</pre>
 * {@code scheduledAt}은 예약된 시각(UTC)이다. 반복 스케줄은 EventBridge의 {@code <aws.scheduler.scheduled-time>}을 넣는다.
 * 같은 신호가 두 번 와도 같은 세션으로 처리되도록 이 값으로 세션을 찾는다.
 *
 * <p><b>스케줄 이름</b> — 반복 {@code anbu-call-{elderId}}(Asia/Seoul 매일), 일회성은 부르는 쪽이 정한다
 * (예: {@code anbu-check-{sessionId}-1}, {@code anbu-postpone-{sessionId}}). 일회성은 실행 뒤 지운다.
 */
package com.anbu.schedule.signal;
