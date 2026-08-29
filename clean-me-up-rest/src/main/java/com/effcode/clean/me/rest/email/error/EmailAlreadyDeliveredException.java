package com.effcode.clean.me.rest.email.error;

import com.effcode.clean.me.rest.common.error.ApplicationException;

/** Thrown when an already delivered email is asked to be sent again. */
public class EmailAlreadyDeliveredException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public EmailAlreadyDeliveredException(String messageId) {
        super("Email " + messageId + " was already delivered");
    }
}
