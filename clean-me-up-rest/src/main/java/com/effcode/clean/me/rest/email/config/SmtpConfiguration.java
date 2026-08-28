package com.effcode.clean.me.rest.email.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.effcode.clean.me.support.SmtpHandler;

/** Wires the legacy support module into the Spring context. */
@Configuration
@EnableConfigurationProperties({ SmtpProperties.class, RetryProperties.class })
public class SmtpConfiguration {

    @Bean
    public SmtpHandler smtpHandler() {
        return new SmtpHandler();
    }
}
