package com.effcode.clean.me.rest.service;

import com.effcode.clean.me.rest.contract.SendEmailRequest;
import com.effcode.clean.me.rest.config.SmtpProperties;
import com.effcode.clean.me.rest.contract.enums.EmailDeliveryStatus;
import com.effcode.clean.me.rest.contract.EmailStatusResponse;
import com.effcode.clean.me.rest.logging.RequestIdFilter;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Component
public class EmailHandler {
    private static final Logger log = LoggerFactory.getLogger(EmailHandler.class);

    private final SmtpHandler smtpHandler;
    private final SmtpProperties smtpProperties;
    private final ThreadPoolTaskExecutor emailExecutor;
    private final EmailStatusStore statusStore;

    public EmailHandler(
            SmtpHandler smtpHandler,
            SmtpProperties smtpProperties,
            @Qualifier("emailExecutor") ThreadPoolTaskExecutor emailExecutor,
            EmailStatusStore statusStore) {
        this.smtpHandler = smtpHandler;
        this.smtpProperties = smtpProperties;
        this.emailExecutor = emailExecutor;
        this.statusStore = statusStore;
    }

    public EmailStatusResponse send(SendEmailRequest request, String idempotencyKey) {
        var reservation = statusStore.reserve(idempotencyKey);
        if (!reservation.created()) {
            log.info("Duplicate email request ignored; returning email {}", reservation.email().id());
            return reservation.email();
        }

        var email = toSmtpEmail(request);
        String requestId = MDC.get(RequestIdFilter.MDC_KEY);
        try {
            emailExecutor.execute(() -> deliver(reservation.email().id(), email, requestId));
            log.info("Email {} queued for {} receiver(s)", reservation.email().id(), email.adrs.length);
            return reservation.email();
        } catch (TaskRejectedException exception) {
            statusStore.remove(reservation.email().id());
            log.warn("Email queue is full; rejecting request for {} receiver(s)", email.adrs.length);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Email queue is full", exception);
        }
    }

    public Optional<EmailStatusResponse> status(String id) {
        return statusStore.find(id);
    }

    private SmtpEmail toSmtpEmail(SendEmailRequest request) {
        var email = new SmtpEmail();
        email.username = smtpProperties.username();
        email.password = smtpProperties.password();
        email.adrs = request.receivers().toArray(String[]::new);
        email.subject = request.subject();
        email.content = request.body();
        return email;
    }

    private void deliver(String emailId, SmtpEmail email, String requestId) {
        if (requestId != null) {
            MDC.put(RequestIdFilter.MDC_KEY, requestId);
        }
        try {
            statusStore.update(emailId, EmailDeliveryStatus.PROCESSING);
            smtpHandler.post(email);
            statusStore.update(emailId, EmailDeliveryStatus.DELIVERED);
            log.info("Email {} delivered to {} receiver(s)", emailId, email.adrs.length);
        } catch (RuntimeException exception) {
            statusStore.update(emailId, EmailDeliveryStatus.FAILED);
            log.error("Email {} delivery failed for {} receiver(s)", emailId, email.adrs.length, exception);
        } finally {
            MDC.remove(RequestIdFilter.MDC_KEY);
        }
    }

}
