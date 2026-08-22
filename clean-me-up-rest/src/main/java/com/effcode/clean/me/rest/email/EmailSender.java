package com.effcode.clean.me.rest.email;

public interface EmailSender {

    void send(LegacyEmailPayload payload);
}
