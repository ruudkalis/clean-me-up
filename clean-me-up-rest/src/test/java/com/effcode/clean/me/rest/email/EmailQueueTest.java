package com.effcode.clean.me.rest.email;

import com.effcode.clean.me.rest.exception.EmailQueueFullException;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class EmailQueueTest {

    @Test
    void retriesTransientFailuresAndEventuallySucceeds() {
        ThreadPoolTaskExecutor executor = immediateExecutor();
        EmailSender sender = mock(EmailSender.class);
        EmailDeliveryFailureHandler failureHandler = mock(EmailDeliveryFailureHandler.class);
        LegacyEmailPayload payload = payload();
        doThrow(new IllegalStateException("first"))
                .doThrow(new IllegalStateException("second"))
                .doNothing()
                .when(sender).send(payload);

        queue(executor, sender, failureHandler).submit(payload);

        verify(sender, org.mockito.Mockito.times(3)).send(payload);
        verify(failureHandler, never()).deliveryExhausted(any(), anyInt(), any());
    }

    @Test
    void delegatesToFailureHandlerWhenRetriesAreExhausted() {
        ThreadPoolTaskExecutor executor = immediateExecutor();
        EmailSender sender = mock(EmailSender.class);
        EmailDeliveryFailureHandler failureHandler = mock(EmailDeliveryFailureHandler.class);
        LegacyEmailPayload payload = payload();
        var failure = new IllegalStateException("unavailable");
        doThrow(failure).when(sender).send(payload);

        queue(executor, sender, failureHandler).submit(payload);

        verify(sender, org.mockito.Mockito.times(3)).send(payload);
        verify(failureHandler).deliveryExhausted(payload, 3, failure);
    }

    @Test
    void reportsBackpressureWhenTheExecutorRejectsTheRequest() {
        ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
        doThrow(new TaskRejectedException("full")).when(executor).execute(any(Runnable.class));
        EmailSender sender = mock(EmailSender.class);

        assertThatThrownBy(() -> queue(executor, sender, mock(EmailDeliveryFailureHandler.class)).submit(payload()))
                .isInstanceOf(EmailQueueFullException.class);
    }

    private static EmailQueue queue(
            ThreadPoolTaskExecutor executor,
            EmailSender sender,
            EmailDeliveryFailureHandler failureHandler) {
        RetryTemplate retryTemplate = RetryTemplate.builder()
                .maxAttempts(3)
                .noBackoff()
                .retryOn(RuntimeException.class)
                .build();
        return new EmailQueue(executor, sender, retryTemplate, failureHandler);
    }

    private static ThreadPoolTaskExecutor immediateExecutor() {
        ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(0).run();
            return null;
        }).when(executor).execute(any(Runnable.class));
        return executor;
    }

    private static LegacyEmailPayload payload() {
        return new LegacyEmailPayload(List.of("receiver@example.com"), "subject", "content");
    }
}
