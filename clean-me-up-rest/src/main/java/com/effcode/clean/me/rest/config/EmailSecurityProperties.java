package com.effcode.clean.me.rest.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("email.security")
public record EmailSecurityProperties(
        @NotBlank String username,
        @NotBlank @Size(min = 16) String password,
        @DefaultValue("60") @Min(1) @Max(100_000) int requestsPerMinute,
        @DefaultValue("20") @Min(1) @Max(10_000) int burstCapacity) {
}
