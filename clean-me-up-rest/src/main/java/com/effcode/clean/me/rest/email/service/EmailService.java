package com.effcode.clean.me.rest.email.service;

import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.domain.EmailReceipt;
import com.effcode.clean.me.rest.email.domain.EmailStatus;

/** Application-level entry point for sending and tracking emails. */
public interface EmailService {

    /**
     * Stores the email durably and makes a first delivery attempt.
     *
     * <p>A failed attempt does not lose the email: it stays
     * {@link com.effcode.clean.me.rest.email.domain.DeliveryStatus#PENDING} and is
     * retried from the stored payload.
     *
     * @param email the email to deliver, never {@code null}
     * @param idempotencyKey optional client key; a repeat of a request that used
     *        the same key returns the original receipt and sends nothing
     * @return a receipt carrying the persisted message id and the resulting status
     * @throws com.effcode.clean.me.rest.email.error.IdempotencyConflictException
     *         if the key was already used for a different email
     */
    EmailReceipt send(Email email, String idempotencyKey);

    /**
     * @param messageId id handed out by {@link #send(Email, String)}
     * @return the current state of that email
     * @throws com.effcode.clean.me.rest.email.error.EmailNotFoundException if the id is unknown
     */
    EmailStatus status(String messageId);

    /**
     * Sends a stored email once more, right now - for messages that have used up
     * their automatic retries. Only the sending is repeated; the payload comes
     * from the database.
     *
     * @throws com.effcode.clean.me.rest.email.error.EmailAlreadyDeliveredException
     *         if the email was delivered already
     */
    EmailStatus retry(String messageId);
}
