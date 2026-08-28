package com.effcode.clean.me.rest.email.submission;

import com.effcode.clean.me.rest.email.persistence.EmailMessage;

/**
 * Outcome of a submission: the stored message plus whether it was created now or
 * recognised as a repeat of an earlier request.
 */
public final class SubmissionResult {

    private final EmailMessage message;
    private final boolean duplicate;

    private SubmissionResult(EmailMessage message, boolean duplicate) {
        this.message = message;
        this.duplicate = duplicate;
    }

    public static SubmissionResult created(EmailMessage message) {
        return new SubmissionResult(message, false);
    }

    public static SubmissionResult duplicate(EmailMessage message) {
        return new SubmissionResult(message, true);
    }

    public EmailMessage getMessage() {
        return message;
    }

    /** {@code true} when an earlier request with the same idempotency key created this message. */
    public boolean isDuplicate() {
        return duplicate;
    }
}
