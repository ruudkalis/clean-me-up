package com.effcode.clean.me.rest.email.api.dto;

import com.effcode.clean.me.rest.email.domain.DeliveryStatus;
import com.effcode.clean.me.rest.email.domain.EmailReceipt;

/** Response body of a successful {@code POST /api/v1/emails}. */
public class SendEmailResponse {

    private final String messageId;
    private final DeliveryStatus status;

    public SendEmailResponse(String messageId, DeliveryStatus status) {
        this.messageId = messageId;
        this.status = status;
    }

    public static SendEmailResponse from(EmailReceipt receipt) {
        return new SendEmailResponse(receipt.getMessageId(), receipt.getStatus());
    }

    public String getMessageId() {
        return messageId;
    }

    public DeliveryStatus getStatus() {
        return status;
    }
}
