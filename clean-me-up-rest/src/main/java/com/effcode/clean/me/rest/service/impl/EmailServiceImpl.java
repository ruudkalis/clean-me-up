package com.effcode.clean.me.rest.service.impl;

import com.effcode.clean.me.rest.service.EmailService;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final SmtpHandler smtpHandler;

    public EmailServiceImpl(SmtpHandler smtpHandler) {
        this.smtpHandler = smtpHandler;
    }

    @Override
    public void send(String adr, String subject, String content) {
        log.debug("Sending email");
        SmtpEmail smtpEmail = new SmtpEmail();
        smtpEmail.adrs = new String[]{adr};
        smtpEmail.content = content;
        smtpEmail.subject = subject;
        smtpEmail.password = "secret";
        smtpEmail.username = "foo";
        smtpHandler.post(smtpEmail);
        log.info("Email sent");
    }

}
