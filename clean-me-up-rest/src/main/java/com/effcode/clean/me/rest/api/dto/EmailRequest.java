package com.effcode.clean.me.rest.api.dto;

public class EmailRequest {

    private String adr;
    private String subject;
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
