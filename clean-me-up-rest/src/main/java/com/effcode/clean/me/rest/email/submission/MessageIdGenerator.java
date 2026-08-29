package com.effcode.clean.me.rest.email.submission;

/** Supplies the correlation id attached to every accepted email. */
public interface MessageIdGenerator {

    String nextId();
}
