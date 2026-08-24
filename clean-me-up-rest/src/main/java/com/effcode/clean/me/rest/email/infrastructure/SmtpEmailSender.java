package com.effcode.clean.me.rest.email.infrastructure;

import org.springframework.stereotype.Component;

import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.domain.EmailDeliveryException;
import com.effcode.clean.me.rest.email.domain.EmailSender;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;

@Component
public class SmtpEmailSender implements EmailSender {

    private final SmtpHandler smtpHandler;
    private final SmtpProperties smtpProperties;

    public SmtpEmailSender(SmtpHandler smtpHandler, SmtpProperties smtpProperties) {
        this.smtpHandler = smtpHandler;
        this.smtpProperties = smtpProperties;
    }

    @Override
    public void send(Email email) {

        if(email.getContent().length() > smtpProperties.getMaxContentLength()) {
            throw new EmailDeliveryException("Email content exceeds maximum length of " + smtpProperties.getMaxContentLength() + " characters");
        }

        SmtpEmail smtpEmail = new SmtpEmail();
        smtpEmail.adrs = email.getAddresses().toArray(new String[0]);
        smtpEmail.subject = email.getSubject();
        smtpEmail.content = email.getContent();
        smtpEmail.username = smtpProperties.getUsername();
        smtpEmail.password = smtpProperties.getPassword();

        smtpHandler.post(smtpEmail);
    }
    
}
