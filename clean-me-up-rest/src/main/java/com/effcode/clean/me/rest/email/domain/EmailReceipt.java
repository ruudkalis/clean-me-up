package com.effcode.clean.me.rest.email.domain;

import java.util.Objects;

/** Result of a successful hand-over of an {@link Email} to the mail transport. */
public final class EmailReceipt {

    private final String messageId;
    private final DeliveryStatus status;
    private final boolean duplicate;

    public EmailReceipt(String messageId, DeliveryStatus status) {
        this(messageId, status, false);
    }

    public EmailReceipt(String messageId, DeliveryStatus status, boolean duplicate) {
        this.messageId = Objects.requireNonNull(messageId, "messageId must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.duplicate = duplicate;
    }

    public String getMessageId() {
        return messageId;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    /** {@code true} when an earlier request with the same idempotency key produced this receipt. */
    public boolean isDuplicate() {
        return duplicate;
    }

    @Override
    public String toString() {
        return "EmailReceipt [messageId=" + messageId + ", status=" + status + ", duplicate=" + duplicate + "]";
    }
}
