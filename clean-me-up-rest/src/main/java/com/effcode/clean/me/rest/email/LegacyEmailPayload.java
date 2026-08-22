package com.effcode.clean.me.rest.email;

import java.util.List;

public record LegacyEmailPayload(
        List<String> receivers,
        String subject,
        String content) {

    public LegacyEmailPayload {
        receivers = List.copyOf(receivers);
    }
}
