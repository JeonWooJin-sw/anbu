package com.anbu.schedule.signal;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import tools.jackson.databind.json.JsonMapper;

/**
 * 배포 환경에서 신호 큐를 받아 {@link SignalHandler#handle}을 부른다 ({@code anbu.schedule.provider=aws}).
 * 백그라운드 스레드 하나가 롱폴링(대기 20초)으로 한 번에 메시지 하나씩 받는다.
 * 처리에 성공하면 메시지를 지우고, 실패하면 지우지 않는다 (가시성 시간 제한 뒤 다시 오고, 계속 실패하면 큐의 DLQ로 간다).
 * 큐 받기 · 지우기 자체가 실패하면 대기 시간을 늘려 가며 다시 시도한다 ({@link #poll}).
 * 앱이 시작을 마치면 받기 시작하고, 종료할 때 스레드를 멈춘다. 메시지 본문은 로그에 남기지 않는다.
 */
@Component
@ConditionalOnProperty(name = "anbu.schedule.provider", havingValue = "aws")
class SqsSignalPoller implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(SqsSignalPoller.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Duration FIRST_WAIT = Duration.ofSeconds(1);
    private static final Duration MAX_WAIT = Duration.ofSeconds(60);

    private final SqsClient sqs = SqsClient.create();
    private final SignalHandler handler;
    private final String queueUrl;
    private volatile boolean running;
    private Thread thread;

    SqsSignalPoller(SignalHandler handler, @Value("${anbu.schedule.aws.queue-url}") String queueUrl) {
        this.handler = handler;
        this.queueUrl = queueUrl;
    }

    @Override
    public void start() {
        running = true;
        thread = Thread.ofPlatform().name("sqs-signal-poller").start(this::poll);
    }

    /** 받기를 멈춘다. 처리 중이던 메시지는 지우지 않은 채로 남아 나중에 다시 온다. */
    @Override
    public void stop() {
        running = false;
        thread.interrupt();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    /**
     * 받기 · 지우기가 실패하면 1초부터 두 배씩 늘려 최대 60초 쉬고 다시 시도한다. 한 번 성공하면 1초로 되돌린다.
     * 권한 · 큐 주소 같은 설정 오류도 멈추지 않으므로, 인프라가 고치면 서버를 다시 띄우지 않아도 다시 받는다.
     */
    private void poll() {
        Duration wait = FIRST_WAIT;
        while (running) {
            try {
                for (Message message : sqs.receiveMessage(r -> r.queueUrl(queueUrl).waitTimeSeconds(20)).messages()) {
                    if (process(message)) {
                        sqs.deleteMessage(r -> r.queueUrl(queueUrl).receiptHandle(message.receiptHandle()));
                    }
                }
                wait = FIRST_WAIT;
            } catch (RuntimeException e) {
                if (!running) {
                    return;
                }
                log.error("signal queue receive/delete failed, retry in {}s", wait.toSeconds(), e);
                try {
                    Thread.sleep(wait);
                } catch (InterruptedException ie) {
                    return;   // stop()이 깨웠다
                }
                wait = wait.multipliedBy(2).compareTo(MAX_WAIT) > 0 ? MAX_WAIT : wait.multipliedBy(2);
            }
        }
    }

    /** @return 처리에 성공했으면 true */
    private boolean process(Message message) {
        try {
            handler.handle(JSON.readValue(message.body(), ScheduleSignal.class));
            return true;
        } catch (RuntimeException e) {
            log.error("signal failed: messageId={}", message.messageId(), e);
            return false;
        }
    }
}
