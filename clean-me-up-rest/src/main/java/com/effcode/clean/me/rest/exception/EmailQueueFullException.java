package com.effcode.clean.me.rest.exception;

public class EmailQueueFullException extends RuntimeException {

    public EmailQueueFullException(Throwable cause) {
        super("Email processing capacity is exhausted", cause);
    }
}
