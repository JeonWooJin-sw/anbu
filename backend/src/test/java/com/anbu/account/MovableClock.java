package com.anbu.account;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** 만료를 시험하려고 시각을 앞으로 돌릴 수 있는 Clock. */
public class MovableClock extends Clock {

    private volatile Instant now = Instant.parse("2026-11-19T00:00:00Z");

    public void advance(Duration d) { now = now.plus(d); }
    @Override public ZoneId getZone() { return ZoneOffset.UTC; }
    @Override public Clock withZone(ZoneId zone) { return this; }
    @Override public Instant instant() { return now; }

    @TestConfiguration
    public static class Config {
        @Bean @Primary MovableClock movableClock() { return new MovableClock(); }
    }
}
