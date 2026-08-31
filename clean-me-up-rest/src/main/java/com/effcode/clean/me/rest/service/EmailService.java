package com.effcode.clean.me.rest.service;

/**
 * Application service for sending email messages.
 */
public interface EmailService {

  /**
   * Sends an email with the given recipient, subject, and body.
   */
  void send(String adr, String subject, String content);

}
