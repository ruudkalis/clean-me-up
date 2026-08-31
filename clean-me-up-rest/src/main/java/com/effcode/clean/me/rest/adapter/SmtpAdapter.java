package com.effcode.clean.me.rest.adapter;

/**
 * Port for delivering email via the legacy SMTP library.
 */
public interface SmtpAdapter {

  /**
   * Sends an email with the given recipient, subject, and body.
   */
  void send(String adr, String subject, String content);

}
