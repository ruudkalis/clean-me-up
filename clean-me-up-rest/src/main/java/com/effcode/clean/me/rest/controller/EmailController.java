package com.effcode.clean.me.rest.controller;

import com.effcode.clean.me.rest.service.EmailHandler;
import com.effcode.clean.me.rest.contract.EmailStatusResponse;
import com.effcode.clean.me.rest.contract.SendEmailRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/emails")
@Tag(name = "Emails", description = "Send emails through the configured SMTP service")
public class EmailController {

    private final EmailHandler emailHandler;

    public EmailController(EmailHandler emailHandler) {
        this.emailHandler = emailHandler;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Send an email",
            description = "Submits an email to the configured SMTP service.",
            responses = {
                    @ApiResponse(responseCode = "202", description = "Email accepted for delivery"),
                    @ApiResponse(responseCode = "400", description = "Request is malformed or invalid"),
                    @ApiResponse(responseCode = "429", description = "Local email queue is full")
            })
    public ResponseEntity<EmailStatusResponse> send(
            @Parameter(description = "Client-generated UUID used to deduplicate retries", required = true)
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 128) String idempotencyKey,
            @Valid @RequestBody SendEmailRequest request) {
        return ResponseEntity.accepted().body(emailHandler.send(request, idempotencyKey));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get email delivery status",
            description = "Returns the current status for an accepted email request.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Email status found"),
                    @ApiResponse(responseCode = "404", description = "Email status is unknown or has expired")
            })
    public ResponseEntity<EmailStatusResponse> status(
            @Parameter(description = "Identifier returned when the email was accepted", example = "email-1")
            @PathVariable String id) {
        return emailHandler.status(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

}
