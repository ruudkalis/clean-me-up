package com.effcode.clean.me.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.effcode.clean.me.rest.common.aop.ServiceExceptionTranslationAspect;
import com.effcode.clean.me.rest.email.config.SmtpProperties;
import com.effcode.clean.me.rest.email.api.EmailController;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;
import com.effcode.clean.me.rest.email.delivery.EmailRetryScheduler;
import com.effcode.clean.me.rest.email.service.EmailService;
import com.effcode.clean.me.support.SmtpHandler;

@SpringBootTest
@ActiveProfiles("test")
class CleanMeRestApplicationTests {

    @Autowired
    private EmailController emailController;

    @Autowired
    private EmailService emailService;

    @Autowired
    private SmtpHandler smtpHandler;

    @Autowired
    private SmtpProperties smtpProperties;

    @Autowired
    private ServiceExceptionTranslationAspect exceptionTranslationAspect;

    @Autowired
    private EmailMessageRepository repository;

    @Autowired
    private EmailRetryScheduler retryScheduler;

    @Autowired
    private Clock clock;

    @Test
    @DisplayName("wires every layer of the application")
    void contextLoads() {
        assertThat(emailController).isNotNull();
        assertThat(emailService).isNotNull();
        assertThat(smtpHandler).isNotNull();
        assertThat(exceptionTranslationAspect).isNotNull();
        assertThat(repository).isNotNull();
        assertThat(retryScheduler).isNotNull();
        assertThat(clock).isNotNull();
    }

    @Test
    @DisplayName("binds the SMTP credentials from configuration")
    void bindsSmtpProperties() {
        assertThat(smtpProperties.getUsername()).isEqualTo("test-user");
        assertThat(smtpProperties.getPassword()).isEqualTo("test-password");
        assertThat(smtpProperties.toString()).doesNotContain("test-password");
    }
}
