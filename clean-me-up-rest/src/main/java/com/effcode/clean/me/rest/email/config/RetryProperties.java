package com.effcode.clean.me.rest.email.config;

import java.time.Duration;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Retry policy for emails whose delivery attempt failed. */
@Validated
@ConfigurationProperties(prefix = "email.retry")
public class RetryProperties {

    /** Total number of delivery attempts, the first one included. */
    @Min(1)
    private int maxAttempts = 5;

    /** Delay before the second attempt; grows by {@link #multiplier} after that. */
    @NotNull
    private Duration initialBackoff = Duration.ofSeconds(30);

    /** Upper bound for the exponential backoff. */
    @NotNull
    private Duration maxBackoff = Duration.ofMinutes(30);

    @Min(1)
    private double multiplier = 2.0;

    /** How many due messages one sweep of the retry scheduler picks up. */
    @Min(1)
    private int batchSize = 50;

    /** Whether the background retry sweep is active. */
    private boolean enabled = true;

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public Duration getInitialBackoff() {
        return initialBackoff;
    }

    public void setInitialBackoff(Duration initialBackoff) {
        this.initialBackoff = initialBackoff;
    }

    public Duration getMaxBackoff() {
        return maxBackoff;
    }

    public void setMaxBackoff(Duration maxBackoff) {
        this.maxBackoff = maxBackoff;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public void setMultiplier(double multiplier) {
        this.multiplier = multiplier;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Exponential backoff for the given attempt number, capped at
     * {@link #getMaxBackoff()}.
     *
     * @param attempts number of attempts already made (1 after the first failure)
     */
    public Duration backoffAfter(int attempts) {
        double factor = Math.pow(multiplier, Math.max(0, attempts - 1));
        double millis = initialBackoff.toMillis() * factor;
        long capped = (long) Math.min(millis, maxBackoff.toMillis());
        return Duration.ofMillis(Math.max(capped, 0L));
    }
}
