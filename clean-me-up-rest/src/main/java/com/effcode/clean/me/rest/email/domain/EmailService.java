package com.effcode.clean.me.rest.email.domain;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final EmailSender emailSender;
    
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    EmailService(EmailSender emailSender) {
        this.emailSender = emailSender;
    }
    
    public void send(Email email) throws EmailDeliveryException {
       
        emailSender.send(email);
        
        // Mask sensitive information in logs
        log.info("Sent email to {} address(es)", email.getAddresses().size());
    } 

}
