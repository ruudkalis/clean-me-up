package com.effcode.clean.me.rest.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.support.RetryTemplate;

@Configuration(proxyBeanMethods = false)
public class EmailRetryConfig {

    @Bean
    RetryTemplate emailRetryTemplate(EmailRetryProperties properties) {
        return RetryTemplate.builder()
                .maxAttempts(properties.maxAttempts())
                .exponentialBackoff(
                        properties.initialDelayMillis(),
                        properties.multiplier(),
                        properties.maxDelayMillis(),
                        true)
                .retryOn(RuntimeException.class)
                .build();
    }
}
