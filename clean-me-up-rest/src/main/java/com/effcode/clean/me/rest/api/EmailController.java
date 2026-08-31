package com.effcode.clean.me.rest.api;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.effcode.clean.me.rest.api.dto.EmailRequest;
import com.effcode.clean.me.rest.service.EmailService;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;

@RestController
@RequestMapping("/api/v1/emails")
public class EmailController {

  public static final String SEND_EMAIL_RATE_LIMITER = "sendEmail";

  private final EmailService emailService;

  public EmailController(EmailService emailService) {
    this.emailService = emailService;
  }

  @PostMapping
  @RateLimiter(name = SEND_EMAIL_RATE_LIMITER)
  public ResponseEntity<Void> send(@Valid @RequestBody EmailRequest request) {
    emailService.send(request.getAdr(), request.getSubject(), request.getContent());

    // No response body; no Location header — no message id in this system.
    return ResponseEntity.status(HttpStatus.CREATED).build();
  }

}
