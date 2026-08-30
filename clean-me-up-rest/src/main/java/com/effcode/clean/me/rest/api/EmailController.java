package com.effcode.clean.me.rest.api;

import com.effcode.clean.me.rest.api.dto.EmailRequest;
import com.effcode.clean.me.rest.service.EmailService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/emails")
public class EmailController {

    private final EmailService emailService;

    public EmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping
    public ResponseEntity<Void> send(@Valid @RequestBody EmailRequest request) {
        emailService.send(request.getAdr(), request.getSubject(), request.getContent());
        return ResponseEntity.status(HttpStatus.CREATED).build(); //no response body needed, empty location header - no id.
    }

}
