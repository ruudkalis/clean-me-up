package com.effcode.clean.me.rest.email.submission;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import com.effcode.clean.me.rest.email.domain.Email;

/**
 * Hashes the payload an idempotency key was first used with.
 *
 * <p>Storing the hash - rather than comparing payloads - lets the service detect
 * a key that is being reused for a different email without keeping a second copy
 * of the content around.
 */
public final class EmailFingerprint {

    /** ASCII unit separator: keeps two addresses from hashing like one joined string. */
    private static final char SEPARATOR = '\u001F';

    private EmailFingerprint() {
        // utility
    }

    public static String of(Email email) {
        StringBuilder canonical = new StringBuilder();
        for (String recipient : email.getRecipients()) {
            canonical.append(recipient).append(SEPARATOR);
        }
        canonical.append(SEPARATOR).append(email.getSubject()).append(SEPARATOR).append(email.getContent());
        return sha256(canonical.toString());
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by every JVM", impossible);
        }
    }
}
