/**
 * 안부 신호 예약과 처리 (02-design §4.2, 03-spec §4.1).
 *
 * <p>{@link com.anbu.schedule.signal.SignalScheduler}가 신호를 예약하고, 예약 시각이 되면 신호가
 * {@link com.anbu.schedule.signal.SignalHandler#handle}로 들어온다. 구현은 설정 {@code anbu.schedule.provider}로 고른다.
 * <ul>
 *   <li>{@code local}(기본값): {@link com.anbu.schedule.signal.LocalSignalScheduler}. 프로세스 안 타이머라
 *       서버를 다시 띄우면 예약이 사라진다. 로컬 · 테스트용.</li>
 *   <li>{@code aws}: 배포 환경용. {@link com.anbu.schedule.signal.AwsSignalScheduler}가 EventBridge Scheduler에
 *       예약하고, 스케줄러가 SQS 큐로 신호를 넣으면 {@link com.anbu.schedule.signal.SqsSignalPoller}가 받아
 *       {@code SignalHandler#handle}을 부른다. 처리에 실패하면 메시지를 지우지 않는다.</li>
 * </ul>
 *
 * <p><b>aws일 때 인프라가 준비할 것</b>
 * <ul>
 *   <li>서버 환경변수: {@code ANBU_SCHEDULE_PROVIDER=aws}, {@code ANBU_SCHEDULE_AWS_QUEUE_URL}(신호 큐 주소),
 *       {@code ANBU_SCHEDULE_AWS_QUEUE_ARN}(신호 큐 ARN), {@code ANBU_SCHEDULE_AWS_ROLE_ARN}(스케줄러 역할 ARN),
 *       {@code ANBU_SCHEDULE_AWS_GROUP}(스케줄 그룹 이름). 자격 증명 · 리전은 S3와 같이 EC2 역할.</li>
 *   <li>스케줄러 역할(신뢰 주체 {@code scheduler.amazonaws.com}): 신호 큐에 {@code sqs:SendMessage}.</li>
 *   <li>서버 역할: 스케줄 그룹에 {@code scheduler:CreateSchedule} · {@code scheduler:UpdateSchedule},
 *       스케줄러 역할에 {@code iam:PassRole}, 신호 큐에 {@code sqs:ReceiveMessage} · {@code sqs:DeleteMessage}.</li>
 *   <li>신호 큐: 표준 큐. 가시성 시간 제한은 60초 이상(세션 열기 최대 8초 + 질문 음성 생성).
 *       재처리 횟수를 넘기면 DLQ로 보낸다.</li>
 * </ul>
 *
 * <p><b>신호 형식</b> — 큐 메시지 본문은 {@link com.anbu.schedule.signal.ScheduleSignal}의 JSON이다.
 * <pre>{@code
 * { "type": "CALL_TIME", "elderId": "7c2d…", "sessionId": null, "scheduledAt": "2026-11-26T00:00:00Z" }
 * }</pre>
 * {@code type}은 {@link com.anbu.schedule.signal.SignalType}({@code CALL_TIME} · {@code CHECK_ANSWERED_1} ·
 * {@code CHECK_ANSWERED_2} · {@code POSTPONE_REMIND} · {@code CHECK_POSTPONED})이고, {@code CALL_TIME} 밖의 신호는
 * {@code sessionId}가 있다.
 * {@code scheduledAt}은 예약된 시각(UTC)이다. 반복 스케줄은 EventBridge의 {@code <aws.scheduler.scheduled-time>}을 넣는다.
 * 같은 신호가 두 번 와도 같은 세션으로 처리되도록 이 값으로 세션을 찾는다.
 *
 * <p><b>스케줄 이름</b> — 반복 {@code anbu-call-{elderId}}(Asia/Seoul 매일), 일회성은 부르는 쪽이 정한다
 * ({@code anbu-check-{sessionId}-1} · {@code -2}, {@code anbu-postpone-{sessionId}}, 나중에 받기 재알림 뒤 확인
 * {@code anbu-check-{sessionId}-3}). 일회성은 실행 뒤 지운다.
 */
package com.anbu.schedule.signal;
