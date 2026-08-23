package com.effcode.clean.me.rest.service;

import com.effcode.clean.me.rest.contract.enums.EmailDeliveryStatus;
import com.effcode.clean.me.rest.contract.EmailStatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class EmailStatusStore {
    private final Map<String, String> idByIdempotencyKey = new HashMap<>();
    private final LinkedHashMap<String, Entry> entriesById = new LinkedHashMap<>();
    private final int maxRecords;
    private final Duration ttl;

    public EmailStatusStore(
            @Value("${email.status.ttl-hours}") long ttlHours,
            @Value("${email.status.max-records}") int maxRecords) {
        if (ttlHours < 1 || maxRecords < 1) {
            throw new IllegalArgumentException("Email status TTL and capacity must be positive");
        }
        this.ttl = Duration.ofHours(ttlHours);
        this.maxRecords = maxRecords;
    }

    public synchronized Reservation reserve(String idempotencyKey) {
        String existingId = idByIdempotencyKey.get(idempotencyKey);
        if (existingId != null) {
            return new Reservation(entriesById.get(existingId).response(), false);
        }

        if (entriesById.size() == maxRecords) {
            removeOldest();
        }
        var entry = new Entry(UUID.randomUUID().toString(), idempotencyKey, Instant.now().plus(ttl));
        entriesById.put(entry.id, entry);
        idByIdempotencyKey.put(idempotencyKey, entry.id);
        return new Reservation(entry.response(), true);
    }

    public synchronized Optional<EmailStatusResponse> find(String id) {
        return Optional.ofNullable(entriesById.get(id)).map(Entry::response);
    }

    public synchronized void update(String id, EmailDeliveryStatus status) {
        Entry entry = entriesById.get(id);
        if (entry != null) {
            entry.status = status;
        }
    }

    public synchronized void remove(String id) {
        Entry entry = entriesById.remove(id);
        if (entry != null) {
            idByIdempotencyKey.remove(entry.idempotencyKey);
        }
    }

    @Scheduled(cron = "${email.status.cleanup-cron:0 0 0 * * *}")
    public synchronized void cleanupExpired() {
        Iterator<Map.Entry<String, Entry>> iterator = entriesById.entrySet().iterator();
        Instant now = Instant.now();
        while (iterator.hasNext()) {
            Entry entry = iterator.next().getValue();
            if (entry.expiresAt.isAfter(now)) {
                return;
            }
            idByIdempotencyKey.remove(entry.idempotencyKey);
            iterator.remove();
        }
    }

    private void removeOldest() {
        Iterator<Map.Entry<String, Entry>> iterator = entriesById.entrySet().iterator();
        Entry entry = iterator.next().getValue();
        idByIdempotencyKey.remove(entry.idempotencyKey);
        iterator.remove();
    }

    public record Reservation(EmailStatusResponse email, boolean created) {
    }

    private static final class Entry {
        private final String id;
        private final String idempotencyKey;
        private final Instant expiresAt;
        private EmailDeliveryStatus status = EmailDeliveryStatus.QUEUED;

        private Entry(String id, String idempotencyKey, Instant expiresAt) {
            this.id = id;
            this.idempotencyKey = idempotencyKey;
            this.expiresAt = expiresAt;
        }

        private EmailStatusResponse response() {
            return new EmailStatusResponse(id, status);
        }
    }
}
