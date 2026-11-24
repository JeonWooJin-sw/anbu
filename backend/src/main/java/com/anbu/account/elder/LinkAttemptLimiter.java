package com.anbu.account.elder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 틀린 연결 번호를 같은 IP에서 10분에 5회까지만 받는다 (03 §1.1).
 *
 * <p>서버 메모리에 둔다. 앱 서버가 2대가 되면(이중화) 서버마다 따로 세므로 최대 10회까지 받을 수 있다.
 * 6자리 번호(100만 가지)라 이 정도는 감수하고, 필요하면 그때 DB로 옮긴다.
 */
@Component
class LinkAttemptLimiter {

    private final Clock clock;
    private final int maxFailures;
    private final Duration window;
    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    LinkAttemptLimiter(Clock clock,
                       @Value("${anbu.link.max-failures}") int maxFailures,
                       @Value("${anbu.link.failure-window}") Duration window) {
        this.clock = clock;
        this.maxFailures = maxFailures;
        this.window = window;
    }

    boolean isBlocked(String ip) {
        Deque<Instant> q = failures.get(ip);
        if (q == null) return false;
        synchronized (q) {
            prune(q);
            return q.size() >= maxFailures;
        }
    }

    void recordFailure(String ip) {
        Deque<Instant> q = failures.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (q) {
            prune(q);
            q.addLast(clock.instant());
        }
    }

    private void prune(Deque<Instant> q) {
        Instant from = clock.instant().minus(window);
        while (!q.isEmpty() && !q.peekFirst().isAfter(from)) q.removeFirst();
    }
}
