package com.effcode.clean.me.rest.email.delivery;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import com.effcode.clean.me.rest.email.config.RetryProperties;
import com.effcode.clean.me.rest.email.domain.DeliveryStatus;
import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.persistence.EmailMessage;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;

@ExtendWith(MockitoExtension.class)
class EmailRetrySchedulerTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private EmailMessageRepository repository;

    @Mock
    private EmailDeliveryService deliveryService;

    private EmailRetryScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new EmailRetryScheduler(repository, deliveryService, new RetryProperties(),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("re-sends every message that is due")
    void retriesDueMessages() {
        when(repository.findDueForRetry(eq(DeliveryStatus.PENDING), eq(NOW), any(Pageable.class)))
                .thenReturn(Arrays.asList(message("first"), message("second")));

        scheduler.retryDueMessages();

        verify(deliveryService).attemptDelivery("first");
        verify(deliveryService).attemptDelivery("second");
    }

    @Test
    @DisplayName("does nothing when no message is due")
    void doesNothingWhenNothingIsDue() {
        when(repository.findDueForRetry(eq(DeliveryStatus.PENDING), eq(NOW), any(Pageable.class)))
                .thenReturn(Collections.<EmailMessage>emptyList());

        scheduler.retryDueMessages();

        verify(deliveryService, never()).attemptDelivery(any(String.class));
    }

    @Test
    @DisplayName("keeps sweeping when one message cannot be retried")
    void continuesAfterFailure() {
        when(repository.findDueForRetry(eq(DeliveryStatus.PENDING), eq(NOW), any(Pageable.class)))
                .thenReturn(Arrays.asList(message("first"), message("second")));
        when(deliveryService.attemptDelivery("first")).thenThrow(new IllegalStateException("locked"));

        scheduler.retryDueMessages();

        verify(deliveryService).attemptDelivery("second");
    }

    private static EmailMessage message(String id) {
        return EmailMessage.pending(id, Email.builder()
                .recipient("a@example.com")
                .subject("Subject")
                .content("Content")
                .build(), NOW);
    }
}
