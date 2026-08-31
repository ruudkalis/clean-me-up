package com.effcode.clean.me.rest.service.impl;

import com.effcode.clean.me.rest.adapter.SmtpAdapter;
import com.effcode.clean.me.rest.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final SmtpAdapter smtpAdapter;

    public EmailServiceImpl(SmtpAdapter smtpAdapter) {
        this.smtpAdapter = smtpAdapter;
    }

    @Override
    public void send(String adr, String subject, String content) {
        log.debug("Sending email");
        smtpAdapter.send(adr, subject, content);
        log.info("Email sent");
    }

}
