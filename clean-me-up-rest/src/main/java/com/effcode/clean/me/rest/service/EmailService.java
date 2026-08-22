package com.effcode.clean.me.rest.service;

import com.effcode.clean.me.rest.config.SmtpEmailProperties;
import com.effcode.clean.me.rest.dto.EmailRequest;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final SmtpHandler mailSender;
    private final SmtpEmailProperties smtpProperties;

    public EmailService(SmtpHandler mailSender, SmtpEmailProperties smtpProperties) {
        this.mailSender = mailSender;
        this.smtpProperties = smtpProperties;
    }

    public void sendSimpleEmail(EmailRequest request) {
        log.info("Initiating email delivery process. Recipient: [{}], Subject: [{}]", request.to(), request.subject());

        if (log.isDebugEnabled()) {
            log.debug("Email text length verified: {} symbols.", request.body().length());
        }
        try {
            SmtpEmail smtpEmail = new SmtpEmail();
            smtpEmail.adrs = new String[]{request.to()};
            smtpEmail.content = request.body();
            smtpEmail.subject = request.subject();
            smtpEmail.password = smtpProperties.password();
            smtpEmail.username = smtpProperties.username();
            mailSender.post(smtpEmail);

            log.info("Successfully delivered email transmission payload packet to endpoint client [{}]", request.to());

        }catch (MailException ex) {
            log.error("SMTP transaction failed while transmitting data packet to destination target [{}]", request.to(), ex);
            throw ex;
        }
    }
}

