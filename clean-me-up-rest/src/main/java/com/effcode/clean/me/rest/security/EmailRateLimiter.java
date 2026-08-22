package com.effcode.clean.me.rest.security;

import com.effcode.clean.me.rest.config.EmailSecurityProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;

/**
 * In-memory, per-application-instance rate limiter.
 *
 * <p>Limits are not shared between replicas and are reset when the application restarts. A gateway
 * or distributed rate limiter should replace this component when a cluster-wide limit is required.
 */
@Component
public class EmailRateLimiter {
    private static final double NANOS_PER_MINUTE = 60_000_000_000D;

    private final int capacity;
    private final double tokensPerNanosecond;
    private final LongSupplier nanoTime;
    private final ConcurrentMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    @Autowired
    public EmailRateLimiter(EmailSecurityProperties properties) {
        this(properties.burstCapacity(), properties.requestsPerMinute(), System::nanoTime);
    }

    EmailRateLimiter(int capacity, int requestsPerMinute, LongSupplier nanoTime) {
        this.capacity = capacity;
        this.tokensPerNanosecond = requestsPerMinute / NANOS_PER_MINUTE;
        this.nanoTime = nanoTime;
    }

    public RateLimitDecision acquire(String principal) {
        long now = nanoTime.getAsLong();
        return buckets.computeIfAbsent(principal, ignored -> new TokenBucket(capacity, now))
                .acquire(now, tokensPerNanosecond, capacity);
    }

    private static final class TokenBucket {
        private double availableTokens;
        private long lastRefillNanos;

        private TokenBucket(int capacity, long now) {
            this.availableTokens = capacity;
            this.lastRefillNanos = now;
        }

        private synchronized RateLimitDecision acquire(long now, double refillRate, int capacity) {
            long elapsedNanos = Math.max(0, now - lastRefillNanos);
            availableTokens = Math.min(capacity, availableTokens + elapsedNanos * refillRate);
            lastRefillNanos = now;

            if (availableTokens >= 1) {
                availableTokens--;
                return RateLimitDecision.allowedRequest();
            }

            double missingTokens = 1 - availableTokens;
            long retryAfterNanos = (long) Math.ceil(missingTokens / refillRate);
            long retryAfterSeconds = (long) Math.ceil(retryAfterNanos / 1_000_000_000D);
            return RateLimitDecision.rejectedRequest(retryAfterSeconds);
        }
    }
}
