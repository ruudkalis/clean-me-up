package com.effcode.clean.me.rest.email.submission;

import java.util.UUID;

import org.springframework.stereotype.Component;

/** Default {@link MessageIdGenerator}, backed by random UUIDs. */
@Component
public class UuidMessageIdGenerator implements MessageIdGenerator {

    @Override
    public String nextId() {
        return UUID.randomUUID().toString();
    }
}
