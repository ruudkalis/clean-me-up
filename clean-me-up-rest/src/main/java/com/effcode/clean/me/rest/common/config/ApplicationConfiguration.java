package com.effcode.clean.me.rest.common.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Application-wide infrastructure beans. */
@Configuration
public class ApplicationConfiguration {

    /** Injected instead of calling {@code now()} statically, so time is testable. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
