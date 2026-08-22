package com.effcode.clean.me.rest.security;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class EmailRateLimiterTest {

    @Test
    void rejectsRequestsAboveTheBurstAndAllowsThemAfterRefill() {
        AtomicLong clock = new AtomicLong();
        var limiter = new EmailRateLimiter(2, 60, clock::get);

        assertThat(limiter.acquire("client").allowed()).isTrue();
        assertThat(limiter.acquire("client").allowed()).isTrue();

        RateLimitDecision rejected = limiter.acquire("client");
        assertThat(rejected.allowed()).isFalse();
        assertThat(rejected.retryAfterSeconds()).isEqualTo(1);

        clock.addAndGet(1_000_000_000L);
        assertThat(limiter.acquire("client").allowed()).isTrue();
    }

    @Test
    void maintainsIndependentBucketsPerPrincipal() {
        var limiter = new EmailRateLimiter(1, 1, () -> 0L);

        assertThat(limiter.acquire("first-client").allowed()).isTrue();
        assertThat(limiter.acquire("first-client").allowed()).isFalse();
        assertThat(limiter.acquire("second-client").allowed()).isTrue();
    }
}
