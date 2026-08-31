package com.effcode.clean.me.rest.adapter;

import org.springframework.stereotype.Component;

import com.effcode.clean.me.rest.config.SmtpProperties;
import com.effcode.clean.me.rest.error.EmailDeliveryException;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;

/**
 * {@link SmtpAdapter} implementation that maps requests onto {@link SmtpHandler}.
 */
@Component
public class SmtpAdapterImpl implements SmtpAdapter {

  private final SmtpHandler smtpHandler;
  private final SmtpProperties smtpProperties;

  public SmtpAdapterImpl(SmtpHandler smtpHandler, SmtpProperties smtpProperties) {
    this.smtpHandler = smtpHandler;
    this.smtpProperties = smtpProperties;
  }

  @Override
  public void send(String adr, String subject, String content) {
    SmtpEmail smtpEmail = new SmtpEmail();
    smtpEmail.adrs = new String[]{adr};
    smtpEmail.subject = subject;
    smtpEmail.content = content;
    smtpEmail.username = smtpProperties.getUsername();
    smtpEmail.password = smtpProperties.getPassword();
    try {
      smtpHandler.post(smtpEmail);
    } catch (Exception ex) {
      throw new EmailDeliveryException(ex);
    }
  }

}
