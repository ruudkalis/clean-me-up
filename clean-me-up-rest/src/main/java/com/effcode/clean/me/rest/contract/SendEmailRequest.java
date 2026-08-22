package com.effcode.clean.me.rest.contract;

import java.util.List;

public record SendEmailRequest(
        List<String> receivers,
        String subject,
        String body) {
}
