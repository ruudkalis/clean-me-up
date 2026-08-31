package com.effcode.clean.me.rest.adapter;

import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;
import org.springframework.stereotype.Component;

@Component
public class SmtpAdapterImpl implements SmtpAdapter {

    private final SmtpHandler smtpHandler;

    public SmtpAdapterImpl(SmtpHandler smtpHandler) {
        this.smtpHandler = smtpHandler;
    }

    @Override
    public void send(String adr, String subject, String content) {
        SmtpEmail smtpEmail = new SmtpEmail();
        smtpEmail.adrs = new String[]{adr};
        smtpEmail.subject = subject;
        smtpEmail.content = content;
        smtpEmail.username = "foo";
        smtpEmail.password = "secret";
        smtpHandler.post(smtpEmail);
    }

}
