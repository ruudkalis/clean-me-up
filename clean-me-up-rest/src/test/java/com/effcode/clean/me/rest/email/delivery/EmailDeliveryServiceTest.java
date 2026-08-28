package com.effcode.clean.me.rest.email.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.effcode.clean.me.rest.email.transport.SmtpEmailSender;
import com.effcode.clean.me.rest.email.config.RetryProperties;
import com.effcode.clean.me.rest.email.error.EmailAlreadyDeliveredException;
import com.effcode.clean.me.rest.email.error.EmailDeliveryException;
import com.effcode.clean.me.rest.email.error.EmailNotFoundException;
import com.effcode.clean.me.rest.email.domain.DeliveryStatus;
import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.persistence.EmailMessage;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmailDeliveryServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private EmailMessageRepository repository;

    @Mock
    private SmtpEmailSender sender;

    private RetryProperties retryProperties;
    private EmailDeliveryService service;

    @BeforeEach
    void setUp() {
        retryProperties = new RetryProperties();
        retryProperties.setMaxAttempts(3);
        retryProperties.setInitialBackoff(Duration.ofSeconds(30));
        retryProperties.setMultiplier(2.0);
        retryProperties.setMaxBackoff(Duration.ofMinutes(30));

        service = new EmailDeliveryService(repository, sender, retryProperties,
                Clock.fixed(NOW, ZoneOffset.UTC));
        when(repository.save(any(EmailMessage.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("marks the message as sent when the transport accepts it")
    void marksSentOnSuccess() {
        EmailMessage message = pendingMessage();

        EmailMessage result = service.attemptDelivery(message);

        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.SENT);
        assertThat(result.getAttempts()).isEqualTo(1);
        assertThat(result.getNextAttemptAt()).isNull();
        assertThat(result.getLastError()).isNull();
        verify(repository).save(message);
    }

    @Test
    @DisplayName("keeps the message pending and schedules a retry when delivery fails")
    void schedulesRetryOnFailure() {
        EmailMessage message = pendingMessage();
        doThrow(new EmailDeliveryException("transport failed", new IllegalStateException("connection refused")))
                .when(sender).send(any(Email.class));

        EmailMessage result = service.attemptDelivery(message);

        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.PENDING);
        assertThat(result.getAttempts()).isEqualTo(1);
        assertThat(result.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofSeconds(30)));
        assertThat(result.getLastError()).contains("connection refused");
    }

    @Test
    @DisplayName("backs off exponentially between attempts")
    void backsOffExponentially() {
        EmailMessage message = pendingMessage();
        doThrow(new EmailDeliveryException("transport failed", new IllegalStateException("down")))
                .when(sender).send(any(Email.class));

        service.attemptDelivery(message);
        assertThat(message.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofSeconds(30)));

        service.attemptDelivery(message);
        assertThat(message.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofSeconds(60)));
    }

    @Test
    @DisplayName("gives up once the attempt budget is used up")
    void givesUpAfterMaxAttempts() {
        EmailMessage message = pendingMessage();
        doThrow(new EmailDeliveryException("transport failed", new IllegalStateException("down")))
                .when(sender).send(any(Email.class));

        for (int i = 0; i < retryProperties.getMaxAttempts(); i++) {
            service.attemptDelivery(message);
        }

        assertThat(message.getAttempts()).isEqualTo(3);
        assertThat(message.getStatus()).isEqualTo(DeliveryStatus.FAILED);
        assertThat(message.getNextAttemptAt()).isNull();
        assertThat(message.isSettled()).isTrue();
    }

    @Test
    @DisplayName("does not send twice when the message is already delivered")
    void isIdempotentForSentMessages() {
        EmailMessage message = pendingMessage();
        message.markSent(NOW);

        service.attemptDelivery(message);

        verify(sender, never()).send(any(Email.class));
        assertThat(message.getAttempts()).isEqualTo(1);
    }

    @Test
    @DisplayName("retries only the sending - the payload comes from the database")
    void retriesUsingStoredPayload() {
        EmailMessage message = pendingMessage();
        when(repository.findById("message-1")).thenReturn(Optional.of(message));

        service.attemptDelivery("message-1");

        verify(sender).send(Email.builder()
                .recipient("a@example.com")
                .subject("Subject")
                .content("Content")
                .build());
    }

    @Test
    @DisplayName("fails loudly for an unknown message id")
    void rejectsUnknownMessageId() {
        when(repository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.attemptDelivery("nope"))
                .isInstanceOf(EmailNotFoundException.class);
    }

    @Test
    @DisplayName("reopening a failed message makes it due again without losing its history")
    void reopenMakesMessageDueAgain() {
        EmailMessage message = pendingMessage();
        doThrow(new EmailDeliveryException("transport failed", new IllegalStateException("down")))
                .when(sender).send(any(Email.class));
        for (int i = 0; i < retryProperties.getMaxAttempts(); i++) {
            service.attemptDelivery(message);
        }
        assertThat(message.getStatus()).isEqualTo(DeliveryStatus.FAILED);
        when(repository.findById("message-1")).thenReturn(Optional.of(message));

        EmailMessage reopened = service.reopen("message-1");

        assertThat(reopened.getStatus()).isEqualTo(DeliveryStatus.PENDING);
        assertThat(reopened.getNextAttemptAt()).isEqualTo(NOW);
        assertThat(reopened.getAttempts()).isEqualTo(3);
    }

    @Test
    @DisplayName("refuses to reopen an email that was already delivered")
    void refusesToReopenSentMessage() {
        EmailMessage message = pendingMessage();
        message.markSent(NOW);
        when(repository.findById("message-1")).thenReturn(Optional.of(message));

        assertThatThrownBy(() -> service.reopen("message-1"))
                .isInstanceOf(EmailAlreadyDeliveredException.class);
    }

    @Test
    @DisplayName("fails loudly when reopening an unknown message id")
    void refusesToReopenUnknownMessage() {
        when(repository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reopen("nope")).isInstanceOf(EmailNotFoundException.class);
    }

    private static EmailMessage pendingMessage() {
        return EmailMessage.pending("message-1", Email.builder()
                .recipient("a@example.com")
                .subject("Subject")
                .content("Content")
                .build(), NOW);
    }
}
