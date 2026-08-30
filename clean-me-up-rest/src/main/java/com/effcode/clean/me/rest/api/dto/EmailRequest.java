package com.effcode.clean.me.rest.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EmailRequest {

    public static final int MAX_CONTENT_LENGTH = 65_000;

    @NotBlank
    @Email
    private String adr;

    @NotBlank
    private String subject;

    @NotBlank
    @Size(max = MAX_CONTENT_LENGTH)
    private String content;

    public EmailRequest() {
    }

    public EmailRequest(String adr, String subject, String content) {
        this.adr = adr;
        this.subject = subject;
        this.content = content;
    }

    public String getAdr() {
        return adr;
    }

    public void setAdr(String adr) {
        this.adr = adr;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
