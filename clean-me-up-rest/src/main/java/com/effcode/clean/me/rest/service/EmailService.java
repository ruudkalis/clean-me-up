package com.effcode.clean.me.rest.service;

public interface EmailService {
    boolean send(String adr, String subject, String content);
}
