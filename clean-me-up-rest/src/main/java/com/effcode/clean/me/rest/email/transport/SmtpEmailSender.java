package com.effcode.clean.me.rest.email.transport;

import org.springframework.stereotype.Service;

import com.effcode.clean.me.rest.email.config.SmtpProperties;
import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.transport.SmtpEmailBuilder;
import com.effcode.clean.me.support.SmtpHandler;

/**
 * Thin adapter around the legacy SMTP transport.
 *
 * <p>It is a separate bean on purpose: the exception-translation aspect advises
 * this boundary, so callers see a single, typed
 * {@link com.effcode.clean.me.rest.email.error.EmailDeliveryException} instead of
 * whatever the legacy library happens to throw.
 */
@Service
public class SmtpEmailSender {

    private final SmtpHandler smtpHandler;
    private final SmtpProperties smtpProperties;

    public SmtpEmailSender(SmtpHandler smtpHandler, SmtpProperties smtpProperties) {
        this.smtpHandler = smtpHandler;
        this.smtpProperties = smtpProperties;
    }

    public void send(Email email) {
        smtpHandler.post(SmtpEmailBuilder.builder()
                .recipients(email.getRecipients())
                .subject(email.getSubject())
                .content(email.getContent())
                .username(smtpProperties.getUsername())
                .password(smtpProperties.getPassword())
                .build());
    }
}
