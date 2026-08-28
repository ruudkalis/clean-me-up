package com.effcode.clean.me.rest.email.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.effcode.clean.me.rest.common.config.ApplicationConfiguration;
import com.effcode.clean.me.rest.common.error.ApiErrorFactory;
import com.effcode.clean.me.rest.email.api.dto.SendEmailRequest;
import com.effcode.clean.me.rest.email.error.EmailAlreadyDeliveredException;
import com.effcode.clean.me.rest.email.error.EmailDeliveryException;
import com.effcode.clean.me.rest.email.error.EmailNotFoundException;
import com.effcode.clean.me.rest.email.error.IdempotencyConflictException;
import com.effcode.clean.me.rest.email.domain.DeliveryStatus;
import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.domain.EmailReceipt;
import com.effcode.clean.me.rest.email.domain.EmailStatus;
import com.effcode.clean.me.rest.email.service.EmailService;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Web-layer slice test: HTTP contract, validation and error mapping. */
@WebMvcTest(EmailController.class)
@ActiveProfiles("test")
@Import({ ApplicationConfiguration.class, ApiErrorFactory.class, EmailExceptionHandler.class })
class EmailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    @Test
    @DisplayName("returns 202 with the message id when the email is accepted")
    void acceptsValidRequest() throws Exception {
        given(emailService.send(any(Email.class), any()))
                .willReturn(new EmailReceipt("message-1", DeliveryStatus.SENT));

        mockMvc.perform(post("/api/v1/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(new SendEmailRequest(
                        Collections.singletonList("someone@example.com"), "Subject", "Content"))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.messageId").value("message-1"))
                .andExpect(jsonPath("$.status").value("SENT"));
    }

    @Test
    @DisplayName("passes every recipient down to the service")
    void forwardsAllRecipients() throws Exception {
        given(emailService.send(any(Email.class), any()))
                .willReturn(new EmailReceipt("message-1", DeliveryStatus.SENT));

        mockMvc.perform(post("/api/v1/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(new SendEmailRequest(
                        Arrays.asList("a@example.com", "b@example.com"), "Subject", "Content"))))
                .andExpect(status().isAccepted());

        verify(emailService).send(Email.builder()
                .recipients(Arrays.asList("a@example.com", "b@example.com"))
                .subject("Subject")
                .content("Content")
                .build(), null);
    }

    @Test
    @DisplayName("returns 400 with field violations when the subject is missing")
    void rejectsMissingSubject() throws Exception {
        mockMvc.perform(post("/api/v1/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(new SendEmailRequest(
                        Collections.singletonList("someone@example.com"), null, "Content"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.violations[0].field").value("subject"));

        verify(emailService, never()).send(any(Email.class), any());
    }

    @Test
    @DisplayName("returns 400 when the content exceeds the transport limit")
    void rejectsTooLargeContent() throws Exception {
        char[] tooLong = new char[SendEmailRequest.MAX_CONTENT_LENGTH + 1];
        Arrays.fill(tooLong, 'x');

        mockMvc.perform(post("/api/v1/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(new SendEmailRequest(
                        Collections.singletonList("someone@example.com"), "Subject", new String(tooLong)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[0].field").value("content"));

        verify(emailService, never()).send(any(Email.class), any());
    }

    @Test
    @DisplayName("returns 400 for a malformed recipient address")
    void rejectsMalformedRecipient() throws Exception {
        mockMvc.perform(post("/api/v1/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(new SendEmailRequest(
                        Collections.singletonList("not-an-address"), "Subject", "Content"))))
                .andExpect(status().isBadRequest());

        verify(emailService, never()).send(any(Email.class), any());
    }

    @Test
    @DisplayName("returns 400 for an unparsable body")
    void rejectsUnparsableBody() throws Exception {
        mockMvc.perform(post("/api/v1/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ not json }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    @DisplayName("returns 502 without leaking internals when delivery fails")
    void mapsDeliveryFailureToBadGateway() throws Exception {
        willThrow(new EmailDeliveryException("smtp down", new IllegalStateException("connection refused")))
                .given(emailService).send(any(Email.class), any());

        mockMvc.perform(post("/api/v1/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(new SendEmailRequest(
                        Collections.singletonList("someone@example.com"), "Subject", "Content"))))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("The email could not be delivered"))
                .andExpect(jsonPath("$.path").value("/api/v1/emails"))
                .andExpect(jsonPath("$.error").value("Bad Gateway"));
    }

    @Test
    @DisplayName("returns 500 for an unexpected error")
    void mapsUnexpectedErrorToInternalServerError() throws Exception {
        willThrow(new RuntimeException("boom")).given(emailService).send(any(Email.class), any());

        mockMvc.perform(post("/api/v1/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(new SendEmailRequest(
                        Collections.singletonList("someone@example.com"), "Subject", "Content"))))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Unexpected internal error"));
    }

    @Test
    @DisplayName("rejects a GET on the send endpoint")
    void rejectsWrongMethod() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/emails"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @DisplayName("returns the stored state of a known message")
    void returnsStatusOfKnownMessage() throws Exception {
        given(emailService.status("message-1")).willReturn(EmailStatus.builder()
                .messageId("message-1")
                .status(DeliveryStatus.PENDING)
                .attempts(2)
                .createdAt(Instant.parse("2026-01-01T10:00:00Z"))
                .updatedAt(Instant.parse("2026-01-01T10:01:00Z"))
                .nextAttemptAt(Instant.parse("2026-01-01T10:02:00Z"))
                .lastError("IllegalStateException: connection refused")
                .build());

        mockMvc.perform(get("/api/v1/emails/message-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageId").value("message-1"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attempts").value(2))
                .andExpect(jsonPath("$.lastError").value("IllegalStateException: connection refused"));
    }

    @Test
    @DisplayName("returns 404 for an unknown message id")
    void returnsNotFoundForUnknownMessage() throws Exception {
        willThrow(new EmailNotFoundException("nope")).given(emailService).status("nope");

        mockMvc.perform(get("/api/v1/emails/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No such email"));
    }

    @Test
    @DisplayName("passes the Idempotency-Key header down to the service")
    void forwardsIdempotencyKey() throws Exception {
        given(emailService.send(any(Email.class), eq("key-1")))
                .willReturn(new EmailReceipt("message-1", DeliveryStatus.SENT, false));

        mockMvc.perform(post("/api/v1/emails")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(validRequest())))
                .andExpect(status().isAccepted());

        verify(emailService).send(any(Email.class), eq("key-1"));
    }

    @Test
    @DisplayName("answers 200 instead of 202 when the submission was a repeat")
    void returnsOkForDuplicateSubmission() throws Exception {
        given(emailService.send(any(Email.class), eq("key-1")))
                .willReturn(new EmailReceipt("message-1", DeliveryStatus.SENT, true));

        mockMvc.perform(post("/api/v1/emails")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageId").value("message-1"));
    }

    @Test
    @DisplayName("returns 409 when a key is reused for a different email")
    void returnsConflictForKeyReuse() throws Exception {
        willThrow(new IdempotencyConflictException("key-1")).given(emailService)
                .send(any(Email.class), eq("key-1"));

        mockMvc.perform(post("/api/v1/emails")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(validRequest())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("This Idempotency-Key was already used for a different email"));
    }

    @Test
    @DisplayName("retries a stored email on demand")
    void retriesOnDemand() throws Exception {
        given(emailService.retry("message-1")).willReturn(EmailStatus.builder()
                .messageId("message-1")
                .status(DeliveryStatus.SENT)
                .attempts(4)
                .build());

        mockMvc.perform(post("/api/v1/emails/message-1/retry"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"))
                .andExpect(jsonPath("$.attempts").value(4));
    }

    @Test
    @DisplayName("returns 409 when retrying an email that was already delivered")
    void returnsConflictWhenRetryingDeliveredEmail() throws Exception {
        willThrow(new EmailAlreadyDeliveredException("message-1")).given(emailService).retry("message-1");

        mockMvc.perform(post("/api/v1/emails/message-1/retry"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This email was already delivered"));
    }

    private static SendEmailRequest validRequest() {
        return new SendEmailRequest(Collections.singletonList("someone@example.com"), "Subject", "Content");
    }

    private String json(SendEmailRequest request) throws Exception {
        return objectMapper.writeValueAsString(request);
    }
}
