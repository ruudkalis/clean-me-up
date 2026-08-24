package com.effcode.clean.me.rest.email.domain;

import java.util.List;

public class Email {
    private final List<String> addresses;
    private final String subject;
    private final String content;

    public List<String> getAddresses() {
        return addresses;
    }

    public String getSubject() {
        return subject;
    }

    public String getContent() {
        return content;
    }

    public Email(List<String> addresses, String subject, String content) {
        if(addresses == null || addresses.isEmpty()) {
            throw new IllegalArgumentException("Addresses cannot be null or empty");
        }
        if(subject == null || subject.trim().isEmpty()) {
            throw new IllegalArgumentException("Subject cannot be null or empty");
        }

        this.addresses = addresses;
        this.subject = subject;
        this.content = content;
    }

}
