package com.effcode.clean.me.rest.email.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.springframework.dao.DataIntegrityViolationException;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.effcode.clean.me.rest.email.delivery.EmailDeliveryService;
import com.effcode.clean.me.rest.email.submission.EmailSubmissionService;
import com.effcode.clean.me.rest.email.submission.SubmissionResult;
import com.effcode.clean.me.rest.email.error.EmailNotFoundException;
import com.effcode.clean.me.rest.email.domain.DeliveryStatus;
import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.domain.EmailReceipt;
import com.effcode.clean.me.rest.email.domain.EmailStatus;
import com.effcode.clean.me.rest.email.persistence.EmailMessage;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;

@ExtendWith(MockitoExtension.class)
class DefaultEmailServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private EmailSubmissionService submissionService;

    @Mock
    private EmailDeliveryService deliveryService;

    @Mock
    private EmailMessageRepository repository;

    @InjectMocks
    private DefaultEmailService service;

    @Test
    @DisplayName("stores the email before attempting to deliver it")
    void storesBeforeDelivering() {
        EmailMessage stored = message();
        when(submissionService.submit(any(Email.class), any())).thenReturn(SubmissionResult.created(stored));
        when(deliveryService.attemptDelivery("message-1")).thenReturn(stored);

        service.send(email(), null);

        InOrder order = inOrder(submissionService, deliveryService);
        order.verify(submissionService).submit(any(Email.class), any());
        order.verify(deliveryService).attemptDelivery("message-1");
    }

    @Test
    @DisplayName("reports the status the delivery attempt ended in")
    void reportsResultingStatus() {
        EmailMessage stored = message();
        EmailMessage sent = message();
        sent.markSent(NOW);
        when(submissionService.submit(any(Email.class), any())).thenReturn(SubmissionResult.created(stored));
        when(deliveryService.attemptDelivery("message-1")).thenReturn(sent);

        EmailReceipt receipt = service.send(email(), null);

        assertThat(receipt.getMessageId()).isEqualTo("message-1");
        assertThat(receipt.getStatus()).isEqualTo(DeliveryStatus.SENT);
    }

    @Test
    @DisplayName("still hands out a receipt when the first attempt failed")
    void reportsPendingWhenDeliveryFailed() {
        EmailMessage stored = message();
        when(submissionService.submit(any(Email.class), any())).thenReturn(SubmissionResult.created(stored));
        when(deliveryService.attemptDelivery("message-1")).thenReturn(stored);

        EmailReceipt receipt = service.send(email(), null);

        assertThat(receipt.getStatus()).isEqualTo(DeliveryStatus.PENDING);
    }

    @Test
    @DisplayName("exposes the stored state of a known message")
    void returnsStatusOfKnownMessage() {
        EmailMessage stored = message();
        when(repository.findById("message-1")).thenReturn(Optional.of(stored));

        EmailStatus status = service.status("message-1");

        assertThat(status.getMessageId()).isEqualTo("message-1");
        assertThat(status.getStatus()).isEqualTo(DeliveryStatus.PENDING);
        assertThat(status.getAttempts()).isZero();
        assertThat(status.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    @DisplayName("reports an unknown message id as not found")
    void rejectsUnknownMessageId() {
        when(repository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.status("nope")).isInstanceOf(EmailNotFoundException.class);
    }

    @Test
    @DisplayName("returns the original receipt for a repeat submission, without sending again")
    void doesNotSendDuplicates() {
        EmailMessage stored = message();
        stored.markSent(NOW);
        when(submissionService.submit(any(Email.class), eq("key-1")))
                .thenReturn(SubmissionResult.duplicate(stored));

        EmailReceipt receipt = service.send(email(), "key-1");

        assertThat(receipt.getMessageId()).isEqualTo("message-1");
        assertThat(receipt.isDuplicate()).isTrue();
        verify(deliveryService, never()).attemptDelivery(any(String.class));
    }

    @Test
    @DisplayName("adopts the winner when a concurrent request took the same key")
    void resolvesIdempotencyRace() {
        EmailMessage winner = message();
        when(submissionService.submit(any(Email.class), eq("key-1")))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));
        when(submissionService.findByIdempotencyKey(any(Email.class), eq("key-1")))
                .thenReturn(SubmissionResult.duplicate(winner));

        EmailReceipt receipt = service.send(email(), "key-1");

        assertThat(receipt.getMessageId()).isEqualTo("message-1");
        assertThat(receipt.isDuplicate()).isTrue();
        verify(deliveryService, never()).attemptDelivery(any(String.class));
    }

    @Test
    @DisplayName("reopens a message before sending it again on a manual retry")
    void retryReopensThenSends() {
        EmailMessage reopened = message();
        when(deliveryService.reopen("message-1")).thenReturn(reopened);
        when(deliveryService.attemptDelivery("message-1")).thenReturn(reopened);

        EmailStatus status = service.retry("message-1");

        InOrder order = inOrder(deliveryService);
        order.verify(deliveryService).reopen("message-1");
        order.verify(deliveryService).attemptDelivery("message-1");
        assertThat(status.getMessageId()).isEqualTo("message-1");
    }

    private static Email email() {
        return Email.builder().recipient("a@example.com").subject("Subject").content("Content").build();
    }

    private static EmailMessage message() {
        return EmailMessage.pending("message-1", email(), NOW);
    }
}
