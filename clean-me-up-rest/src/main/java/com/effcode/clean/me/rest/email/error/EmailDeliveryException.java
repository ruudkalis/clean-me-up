package com.effcode.clean.me.rest.email.error;

import com.effcode.clean.me.rest.common.error.ApplicationException;

/**
 * Thrown when a technically valid email could not be handed over to the mail
 * transport. Signals a downstream problem, never a client mistake.
 */
public class EmailDeliveryException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public EmailDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
