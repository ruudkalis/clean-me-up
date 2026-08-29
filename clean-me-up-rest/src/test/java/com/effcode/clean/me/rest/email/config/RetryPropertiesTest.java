package com.effcode.clean.me.rest.email.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RetryPropertiesTest {

    @Test
    @DisplayName("grows the backoff exponentially with each attempt")
    void growsExponentially() {
        RetryProperties properties = new RetryProperties();
        properties.setInitialBackoff(Duration.ofSeconds(30));
        properties.setMultiplier(2.0);
        properties.setMaxBackoff(Duration.ofMinutes(30));

        assertThat(properties.backoffAfter(1)).isEqualTo(Duration.ofSeconds(30));
        assertThat(properties.backoffAfter(2)).isEqualTo(Duration.ofSeconds(60));
        assertThat(properties.backoffAfter(3)).isEqualTo(Duration.ofSeconds(120));
    }

    @Test
    @DisplayName("never waits longer than the configured maximum")
    void capsAtMaxBackoff() {
        RetryProperties properties = new RetryProperties();
        properties.setInitialBackoff(Duration.ofSeconds(30));
        properties.setMultiplier(10.0);
        properties.setMaxBackoff(Duration.ofMinutes(5));

        assertThat(properties.backoffAfter(10)).isEqualTo(Duration.ofMinutes(5));
    }
}
