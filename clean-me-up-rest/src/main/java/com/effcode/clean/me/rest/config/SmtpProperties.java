package com.effcode.clean.me.rest.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("smtp")
public record SmtpProperties(
        @NotBlank String username,
        @NotBlank String password) {
}
