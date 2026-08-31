package com.effcode.clean.me.rest.error;

public class EmailDeliveryException extends RuntimeException {

  private static final String MESSAGE = "Failed to deliver email.";

  public EmailDeliveryException(Throwable cause) {
    super(MESSAGE, cause);
  }

}
