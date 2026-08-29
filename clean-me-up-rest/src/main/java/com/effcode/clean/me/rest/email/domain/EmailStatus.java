package com.effcode.clean.me.rest.email.domain;

import java.time.Instant;

/** Read model describing where a submitted email stands in its lifecycle. */
public final class EmailStatus {

    private final String messageId;
    private final DeliveryStatus status;
    private final int attempts;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Instant nextAttemptAt;
    private final String lastError;

    private EmailStatus(Builder builder) {
        this.messageId = builder.messageId;
        this.status = builder.status;
        this.attempts = builder.attempts;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
        this.nextAttemptAt = builder.nextAttemptAt;
        this.lastError = builder.lastError;
    }

    public static Builder builder() {
        return new Builder();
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

    /** Fluent builder for {@link EmailStatus}. */
    public static final class Builder {

        private String messageId;
        private DeliveryStatus status;
        private int attempts;
        private Instant createdAt;
        private Instant updatedAt;
        private Instant nextAttemptAt;
        private String lastError;

        private Builder() {
            // use EmailStatus.builder()
        }

        public Builder messageId(String messageId) {
            this.messageId = messageId;
            return this;
        }

        public Builder status(DeliveryStatus status) {
            this.status = status;
            return this;
        }

        public Builder attempts(int attempts) {
            this.attempts = attempts;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public Builder nextAttemptAt(Instant nextAttemptAt) {
            this.nextAttemptAt = nextAttemptAt;
            return this;
        }

        public Builder lastError(String lastError) {
            this.lastError = lastError;
            return this;
        }

        public EmailStatus build() {
            return new EmailStatus(this);
        }
    }
}
