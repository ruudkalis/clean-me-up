package com.effcode.clean.me.rest.controller;

import com.effcode.clean.me.rest.service.EmailHandler;
import com.effcode.clean.me.rest.contract.SendEmailRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/emails")
public class EmailController {

    private final EmailHandler emailHandler;

    public EmailController(EmailHandler emailHandler) {
        this.emailHandler = emailHandler;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> send(@RequestBody SendEmailRequest request) {
        emailHandler.send(request);
        return ResponseEntity.accepted().build();
    }

}
