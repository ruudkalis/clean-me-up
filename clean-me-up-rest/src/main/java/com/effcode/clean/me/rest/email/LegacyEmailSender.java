package com.effcode.clean.me.rest.email;

import com.effcode.clean.me.rest.config.SmtpProperties;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;
import org.springframework.stereotype.Service;

@Service
public class LegacyEmailSender implements EmailSender {

    private final SmtpHandler smtpHandler;
    private final SmtpProperties smtpProperties;

    public LegacyEmailSender(SmtpHandler smtpHandler, SmtpProperties smtpProperties) {
        this.smtpHandler = smtpHandler;
        this.smtpProperties = smtpProperties;
    }

    @Override
    public void send(LegacyEmailPayload payload) {
        var email = new SmtpEmail();
        email.username = smtpProperties.username();
        email.password = smtpProperties.password();
        email.adrs = payload.receivers().toArray(String[]::new);
        email.subject = payload.subject();
        email.content = payload.content();

        smtpHandler.post(email);
    }
}
