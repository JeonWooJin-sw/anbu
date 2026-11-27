package com.anbu.schedule.signal;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.ActionAfterCompletion;
import software.amazon.awssdk.services.scheduler.model.ConflictException;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindow;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindowMode;
import software.amazon.awssdk.services.scheduler.model.Target;
import tools.jackson.databind.json.JsonMapper;

/**
 * 배포 환경용 예약 ({@code anbu.schedule.provider=aws}). EventBridge Scheduler가 예약 시각에 신호 JSON을 SQS 큐에 넣고,
 * {@link SqsSignalPoller}가 받아 처리한다. 예약은 AWS에 남으므로 서버를 다시 띄워도 사라지지 않는다.
 * 자격 증명 · 리전은 SDK 기본 체인(EC2 역할)을 쓴다. 예약 호출이 실패하면 {@code SdkException}을 그대로 던진다.
 */
@Component
@ConditionalOnProperty(name = "anbu.schedule.provider", havingValue = "aws")
class AwsSignalScheduler implements SignalScheduler {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final DateTimeFormatter AT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss").withZone(ZoneOffset.UTC);
    private static final FlexibleTimeWindow OFF = FlexibleTimeWindow.builder().mode(FlexibleTimeWindowMode.OFF).build();

    private final SchedulerClient scheduler = SchedulerClient.create();
    private final String group;
    private final String queueArn;
    private final String roleArn;

    AwsSignalScheduler(@Value("${anbu.schedule.aws.group}") String group,
                       @Value("${anbu.schedule.aws.queue-arn}") String queueArn,
                       @Value("${anbu.schedule.aws.role-arn}") String roleArn) {
        this.group = group;
        this.queueArn = queueArn;
        this.roleArn = roleArn;
    }

    /** 없으면 만들고, 이미 있으면(Conflict) 같은 내용으로 바꾼다. */
    @Override
    public void upsertDaily(UUID elderId, LocalTime callTime) {
        String name = "anbu-call-" + elderId;
        String expression = "cron(%d %d * * ? *)".formatted(callTime.getMinute(), callTime.getHour());
        // scheduledAt 자리는 EventBridge가 실행 때 예약 시각(UTC ISO 8601)으로 바꿔 넣는다
        String input = JSON.createObjectNode()
                .put("type", SignalType.CALL_TIME.name())
                .put("elderId", elderId.toString())
                .putNull("sessionId")
                .put("scheduledAt", "<aws.scheduler.scheduled-time>")
                .toString();
        Target target = target(input);
        try {
            scheduler.createSchedule(r -> r.groupName(group).name(name)
                    .scheduleExpression(expression).scheduleExpressionTimezone("Asia/Seoul")
                    .flexibleTimeWindow(OFF).target(target));
        } catch (ConflictException e) {
            scheduler.updateSchedule(r -> r.groupName(group).name(name)
                    .scheduleExpression(expression).scheduleExpressionTimezone("Asia/Seoul")
                    .flexibleTimeWindow(OFF).target(target));
        }
    }

    /** {@code at}(UTC, 초 단위)에 한 번 보내고 실행 뒤 스케줄을 지운다. 같은 이름이 이미 있으면(Conflict) 아무것도 하지 않는다. */
    @Override
    public void scheduleOnce(String name, Instant at, ScheduleSignal signal) {
        try {
            scheduler.createSchedule(r -> r.groupName(group).name(name)
                    .scheduleExpression("at(" + AT.format(at) + ")").scheduleExpressionTimezone("UTC")
                    .flexibleTimeWindow(OFF).actionAfterCompletion(ActionAfterCompletion.DELETE)
                    .target(target(JSON.writeValueAsString(signal))));
        } catch (ConflictException e) {
            // 이미 예약돼 있다
        }
    }

    private Target target(String input) {
        return Target.builder().arn(queueArn).roleArn(roleArn).input(input).build();
    }
}
