package com.effcode.clean.me.rest.email.api;

import javax.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.domain.EmailService;

@RestController
public class EmailController {

    private final EmailService emailService;

    EmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/api/v1/email")
    public ResponseEntity<Void> send(@Valid @RequestBody EmailRequest emailRequest) {

            emailService.send(new Email(emailRequest.getAddresses(), emailRequest.getSubject(), emailRequest.getContent()));
            return ResponseEntity.accepted().build();
    }
}
