package com.effcode.clean.me.rest.config;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("email.delivery.retry")
public record EmailRetryProperties(
        @DefaultValue("3") @Min(1) @Max(10) int maxAttempts,
        @DefaultValue("250") @Min(1) @Max(60_000) long initialDelayMillis,
        @DefaultValue("2.0") @DecimalMin("1.0") @DecimalMax("10.0") double multiplier,
        @DefaultValue("5000") @Min(1) @Max(300_000) long maxDelayMillis) {

    public EmailRetryProperties {
        if (maxDelayMillis < initialDelayMillis) {
            throw new IllegalArgumentException("maxDelayMillis must be greater than or equal to initialDelayMillis");
        }
    }
}
