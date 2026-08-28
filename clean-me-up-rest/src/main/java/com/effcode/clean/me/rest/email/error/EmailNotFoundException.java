package com.effcode.clean.me.rest.email.error;

import com.effcode.clean.me.rest.common.error.ApplicationException;

/** Thrown when no email is stored under the requested message id. */
public class EmailNotFoundException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public EmailNotFoundException(String messageId) {
        super("No email found for messageId " + messageId);
    }
}
