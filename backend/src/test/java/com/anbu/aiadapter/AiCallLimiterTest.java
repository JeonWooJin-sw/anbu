package com.anbu.aiadapter;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anbu.TestcontainersConfiguration;
import com.anbu.aiadapter.api.AiUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** 실제 PostgreSQL(마이그레이션 적용)에서 하루 한도를 센다. 테스트마다 다른 provider 이름을 써서 서로 섞이지 않게 한다. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(TestcontainersConfiguration.class)
class AiCallLimiterTest {

    @Autowired
    AiCallLimiter limiter;

    @Test
    void 한도까지는_통과하고_넘으면_실패한다() {
        limiter.acquire("test-a", 2);
        limiter.acquire("test-a", 2);

        assertThatThrownBy(() -> limiter.acquire("test-a", 2)).isInstanceOf(AiUnavailableException.class);
    }

    @Test
    void provider마다_따로_센다() {
        limiter.acquire("test-b", 1);
        limiter.acquire("test-c", 1);

        assertThatThrownBy(() -> limiter.acquire("test-b", 1)).isInstanceOf(AiUnavailableException.class);
    }

    @Test
    void 한도가_0이면_바로_실패한다() {
        assertThatThrownBy(() -> limiter.acquire("test-d", 0)).isInstanceOf(AiUnavailableException.class);
    }
}
