package com.effcode.clean.me.rest.service;

import com.effcode.clean.me.rest.contract.enums.EmailDeliveryStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailStatusStoreTest {

    private final EmailStatusStore store = new EmailStatusStore(24, 10_000);

    @Test
    void reservesOneRecordForDuplicateRequestsAndTracksItsStatus() {
        var first = store.reserve("idempotency-key");
        var duplicate = store.reserve("idempotency-key");

        assertThat(first.created()).isTrue();
        assertThat(duplicate.created()).isFalse();
        assertThat(duplicate.email().id()).isEqualTo(first.email().id());
        assertThat(first.email().status()).isEqualTo(EmailDeliveryStatus.QUEUED);

        store.update(first.email().id(), EmailDeliveryStatus.DELIVERED);

        assertThat(store.find(first.email().id()))
                .get()
                .extracting(email -> email.status())
                .isEqualTo(EmailDeliveryStatus.DELIVERED);
    }

    @Test
    void removesEmailAndItsIdempotencyReservation() {
        var reservation = store.reserve("idempotency-key");

        store.remove(reservation.email().id());

        assertThat(store.find(reservation.email().id())).isEmpty();
        assertThat(store.reserve("idempotency-key").created()).isTrue();
    }

    @Test
    void evictsOnlyTheOldestRecordWhenAtCapacity() {
        var limitedStore = new EmailStatusStore(24, 1);
        var first = limitedStore.reserve("first-key");
        var second = limitedStore.reserve("second-key");

        assertThat(limitedStore.find(first.email().id())).isEmpty();
        assertThat(limitedStore.find(second.email().id())).isPresent();
    }
}
