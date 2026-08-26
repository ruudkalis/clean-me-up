package com.effcode.clean.me.rest.service;

import com.effcode.clean.me.rest.config.SmtpProperties;
import com.effcode.clean.me.rest.contract.enums.EmailDeliveryStatus;
import com.effcode.clean.me.rest.contract.SendEmailRequest;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailHandlerTest {

    @Test
    void queuesAnIdenticalRequestOnlyOnce() {
        ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
        var handler = new EmailHandler(
                mock(SmtpHandler.class), new SmtpProperties("user", "password"), executor,
                new EmailStatusStore(24, 10_000));
        var request = new SendEmailRequest(List.of("receiver@example.com"), "subject", "body");

        var first = handler.send(request, "key-1");
        var duplicate = handler.send(request, "key-1");

        verify(executor, times(1)).execute(any(Runnable.class));
        assertThat(duplicate.id()).isEqualTo(first.id());
    }

    @Test
    void deliversQueuedEmailWithTheConfiguredSmtpCredentials() {
        SmtpHandler smtpHandler = mock(SmtpHandler.class);
        ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
        EmailStatusStore statusStore = new EmailStatusStore(24, 10_000);
        var handler = new EmailHandler(smtpHandler, new SmtpProperties("user", "password"), executor, statusStore);
        var request = new SendEmailRequest(List.of("receiver@example.com"), "subject", "body");

        var response = handler.send(request, "key-1");
        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        verify(executor).execute(task.capture());

        task.getValue().run();

        ArgumentCaptor<SmtpEmail> email = ArgumentCaptor.forClass(SmtpEmail.class);
        verify(smtpHandler).post(email.capture());
        assertThat(email.getValue().username).isEqualTo("user");
        assertThat(email.getValue().password).isEqualTo("password");
        assertThat(email.getValue().adrs).containsExactly("receiver@example.com");
        assertThat(email.getValue().subject).isEqualTo("subject");
        assertThat(email.getValue().content).isEqualTo("body");
        assertThat(statusStore.find(response.id())).get()
                .extracting(delivery -> delivery.status())
                .isEqualTo(EmailDeliveryStatus.DELIVERED);
    }

    @Test
    void recordsFailedDeliveryWhenTheSupportAdapterThrows() {
        SmtpHandler smtpHandler = mock(SmtpHandler.class);
        doThrow(new IllegalStateException("SMTP unavailable")).when(smtpHandler).post(any());
        ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
        EmailStatusStore statusStore = new EmailStatusStore(24, 10_000);
        var handler = new EmailHandler(smtpHandler, new SmtpProperties("user", "password"), executor, statusStore);

        var response = handler.send(new SendEmailRequest(List.of("receiver@example.com"), "subject", "body"), "key-1");
        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        verify(executor).execute(task.capture());

        task.getValue().run();

        assertThat(statusStore.find(response.id())).get()
                .extracting(delivery -> delivery.status())
                .isEqualTo(EmailDeliveryStatus.FAILED);
    }

    @Test
    void rejectsTheRequestWhenTheEmailQueueIsFull() {
        ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
        doThrow(new TaskRejectedException("queue full")).when(executor).execute(any(Runnable.class));
        var handler = new EmailHandler(
                mock(SmtpHandler.class), new SmtpProperties("user", "password"), executor,
                new EmailStatusStore(24, 10_000));

        assertThatThrownBy(() -> handler.send(new SendEmailRequest(
                List.of("receiver@example.com"), "subject", "body"), "key-1"))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .hasMessageContaining("429 TOO_MANY_REQUESTS");
    }
}
