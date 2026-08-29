package com.effcode.clean.me.rest.email.error;

import com.effcode.clean.me.rest.common.error.ApplicationException;

/** Thrown when a known idempotency key is reused for a different email. */
public class IdempotencyConflictException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public IdempotencyConflictException(String idempotencyKey) {
        super("Idempotency key " + idempotencyKey + " was already used for a different email");
    }
}
