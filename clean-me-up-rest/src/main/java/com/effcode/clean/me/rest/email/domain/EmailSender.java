package com.effcode.clean.me.rest.email.domain;

public interface EmailSender {

    void send(Email email) throws EmailDeliveryException;
    
}