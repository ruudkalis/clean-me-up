package com.effcode.clean.me.rest.email.api;

import javax.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.effcode.clean.me.rest.email.api.dto.EmailStatusResponse;
import com.effcode.clean.me.rest.email.api.dto.SendEmailRequest;
import com.effcode.clean.me.rest.email.api.dto.SendEmailResponse;
import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.domain.EmailReceipt;
import com.effcode.clean.me.rest.email.service.EmailService;

/**
 * Public email endpoint, versioned so the contract can evolve.
 *
 * <p>The controller only translates between HTTP and the domain: validation is
 * declarative on the request DTO and error handling lives in
 * {@link EmailExceptionHandler} and the shared
 * {@link com.effcode.clean.me.rest.common.error.GlobalExceptionHandler}.
 */
@RestController
@RequestMapping(path = "/api/v1/emails", produces = MediaType.APPLICATION_JSON_VALUE)
public class EmailController {

    static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final EmailService emailService;

    public EmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    /**
     * Accepts an email for delivery. The email is stored before the first
     * attempt, so a temporary transport failure is retried in the background
     * rather than reported back to the caller.
     *
     * <p>Send an {@code Idempotency-Key} header to make retrying the request
     * safe: a repeat returns the original receipt with {@code 200 OK} instead of
     * sending a second email, while a fresh submission answers {@code 202}.
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SendEmailResponse> send(
            @RequestHeader(name = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @Valid @RequestBody SendEmailRequest request) {
        EmailReceipt receipt = emailService.send(Email.builder()
                .recipients(request.getRecipients())
                .subject(request.getSubject())
                .content(request.getContent())
                .build(), idempotencyKey);

        HttpStatus status = receipt.isDuplicate() ? HttpStatus.OK : HttpStatus.ACCEPTED;
        return ResponseEntity.status(status).body(SendEmailResponse.from(receipt));
    }

    /** Lets a client follow up on an email it submitted earlier. */
    @GetMapping(path = "/{messageId}")
    public EmailStatusResponse status(@PathVariable String messageId) {
        return EmailStatusResponse.from(emailService.status(messageId));
    }

    /**
     * Sends a stored email again, right now. Meant for messages that used up
     * their automatic retries; only the sending is repeated.
     */
    @PostMapping(path = "/{messageId}/retry")
    public EmailStatusResponse retry(@PathVariable String messageId) {
        return EmailStatusResponse.from(emailService.retry(messageId));
    }
}
