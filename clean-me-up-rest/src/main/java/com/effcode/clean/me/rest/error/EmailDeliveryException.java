package com.effcode.clean.me.rest.error;

/**
 * Raised when the legacy SMTP library fails to deliver a message.
 */
public class EmailDeliveryException extends RuntimeException {

  private static final String MESSAGE = "Failed to deliver email.";

  /**
   * @param cause underlying library or transport failure
   */
  public EmailDeliveryException(Throwable cause) {
    super(MESSAGE, cause);
  }

}
