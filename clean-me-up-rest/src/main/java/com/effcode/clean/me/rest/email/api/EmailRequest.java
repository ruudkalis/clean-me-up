package com.effcode.clean.me.rest.email.api;

import java.util.List;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

public class EmailRequest {
    @NotEmpty    
    private final List<@javax.validation.constraints.Email @NotBlank String> addresses;
    @NotBlank
    private final String subject;
    @NotNull 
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

    public EmailRequest(List<String> addresses, String subject, String content) {
        this.addresses = addresses;
        this.subject = subject;
        this.content = content;
    }
    
}
