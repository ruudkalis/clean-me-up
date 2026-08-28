package com.effcode.clean.me.rest.email.domain;

/** Lifecycle of a submitted email, as stored in the database and exposed to clients. */
public enum DeliveryStatus {

    /** Persisted and waiting for its (next) delivery attempt. */
    PENDING,

    /** Handed over to the mail transport successfully. */
    SENT,

    /** Every retry has been used up; no further attempt will be made automatically. */
    FAILED
}
