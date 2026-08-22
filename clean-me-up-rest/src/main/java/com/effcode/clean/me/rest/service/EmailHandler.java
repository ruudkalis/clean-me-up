package com.effcode.clean.me.rest.service;

import com.effcode.clean.me.rest.contract.SendEmailRequest;
import com.effcode.clean.me.rest.email.EmailQueue;
import com.effcode.clean.me.rest.email.LegacyEmailPayload;
import com.effcode.clean.me.rest.validation.EmailRequestPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EmailHandler {

    private static final Logger log = LoggerFactory.getLogger(EmailHandler.class);

    private final EmailQueue emailQueue;
    private final EmailRequestPolicy requestPolicy;

    public EmailHandler(EmailQueue emailQueue, EmailRequestPolicy requestPolicy) {
        this.emailQueue = emailQueue;
        this.requestPolicy = requestPolicy;
    }

    public void send(SendEmailRequest request) {
        requestPolicy.validate(request);

        var payload = new LegacyEmailPayload(
                request.receivers(),
                request.subject(),
                request.body());
        emailQueue.submit(payload);
        log.info("Email accepted for {} receiver(s)", request.receivers().size());
    }
}
