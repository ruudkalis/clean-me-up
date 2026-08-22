package com.effcode.clean.me.rest.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("email.executor")
public record EmailExecutorProperties(
        @DefaultValue("4") @Min(1) @Max(100) int poolSize,
        @DefaultValue("100") @Min(1) @Max(100_000) int queueCapacity,
        @DefaultValue("30") @Min(0) @Max(300) int shutdownAwaitSeconds) {
}
