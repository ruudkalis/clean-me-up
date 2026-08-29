package com.effcode.clean.me.rest.email.api.dto;

import java.time.Instant;

import com.effcode.clean.me.rest.email.domain.DeliveryStatus;
import com.effcode.clean.me.rest.email.domain.EmailStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

/** Response body of {@code GET /api/v1/emails/{messageId}}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EmailStatusResponse {

    private final String messageId;
    private final DeliveryStatus status;
    private final int attempts;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Instant nextAttemptAt;
    private final String lastError;

    public EmailStatusResponse(String messageId, DeliveryStatus status, int attempts, Instant createdAt,
            Instant updatedAt, Instant nextAttemptAt, String lastError) {
        this.messageId = messageId;
        this.status = status;
        this.attempts = attempts;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.nextAttemptAt = nextAttemptAt;
        this.lastError = lastError;
    }

    public static EmailStatusResponse from(EmailStatus status) {
        return new EmailStatusResponse(status.getMessageId(), status.getStatus(), status.getAttempts(),
                status.getCreatedAt(), status.getUpdatedAt(), status.getNextAttemptAt(), status.getLastError());
    }

    public String getMessageId() {
        return messageId;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public String getLastError() {
        return lastError;
    }
}
