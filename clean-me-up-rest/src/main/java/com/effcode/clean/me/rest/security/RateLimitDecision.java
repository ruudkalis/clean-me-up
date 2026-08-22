package com.effcode.clean.me.rest.security;

public record RateLimitDecision(boolean allowed, long retryAfterSeconds) {

    static RateLimitDecision allowedRequest() {
        return new RateLimitDecision(true, 0);
    }

    static RateLimitDecision rejectedRequest(long retryAfterSeconds) {
        return new RateLimitDecision(false, Math.max(1, retryAfterSeconds));
    }
}
