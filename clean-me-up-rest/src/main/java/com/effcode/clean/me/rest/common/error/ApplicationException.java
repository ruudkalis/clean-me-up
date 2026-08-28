package com.effcode.clean.me.rest.common.error;

/**
 * Base class for failures this application raises deliberately.
 *
 * <p>The exception-translation aspect lets these through untouched: they already
 * carry the meaning the API wants to express, unlike the untyped exceptions of
 * the legacy transport.
 */
public abstract class ApplicationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    protected ApplicationException(String message) {
        super(message);
    }

    protected ApplicationException(String message, Throwable cause) {
        super(message, cause);
    }
}
