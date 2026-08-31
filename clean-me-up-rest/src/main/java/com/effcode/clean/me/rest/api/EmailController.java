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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * REST endpoints for sending email messages.
 */
@Tag(name = "Emails", description = "Send email messages")
@RestController
@RequestMapping("/api/v1/emails")
public class EmailController {

  public static final String SEND_EMAIL_RATE_LIMITER = "sendEmail";

  private final EmailService emailService;

  public EmailController(EmailService emailService) {
    this.emailService = emailService;
  }

  /**
   * Accepts an email request and delivers it synchronously via SMTP.
   *
   * @param request validated recipient, subject, and body
   * @return 201 when the message is accepted for delivery
   */
  @Operation(summary = "Send an email")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Email accepted for delivery"),
      @ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON",
          content = @Content(mediaType = "application/problem+json")),
      @ApiResponse(responseCode = "401", description = "Invalid or missing API key",
          content = @Content(mediaType = "application/problem+json")),
      @ApiResponse(responseCode = "429", description = "Rate limit exceeded",
          content = @Content(mediaType = "application/problem+json")),
      @ApiResponse(responseCode = "502", description = "Email delivery failed",
          content = @Content(mediaType = "application/problem+json")),
  })
  @PostMapping
  @RateLimiter(name = SEND_EMAIL_RATE_LIMITER)
  public ResponseEntity<Void> send(@Valid @RequestBody EmailRequest request) {
    emailService.send(request.getAdr(), request.getSubject(), request.getContent());

    return ResponseEntity.status(HttpStatus.CREATED).build();
  }

}
