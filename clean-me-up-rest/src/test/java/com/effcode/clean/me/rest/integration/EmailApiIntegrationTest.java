package com.effcode.clean.me.rest.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import com.effcode.clean.me.rest.email.api.dto.SendEmailRequest;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;
import com.effcode.clean.me.rest.email.delivery.EmailRetryScheduler;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;
import com.jayway.jsonpath.JsonPath;

/**
 * End-to-end test over the real HTTP stack, database and fully wired context
 * (controller, validation, AOP error handling, services, retry sweep).
 * Only the legacy SMTP transport itself is replaced by a mock.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class EmailApiIntegrationTest {

    private static final String ENDPOINT = "/api/v1/emails";

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private EmailMessageRepository repository;

    @Autowired
    private EmailRetryScheduler retryScheduler;

    @MockBean
    private SmtpHandler smtpHandler;

    @AfterEach
    void clearMessages() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("accepts a valid email and hands it to the SMTP transport")
    void sendsEmailEndToEnd() {
        ResponseEntity<String> response = post(new SendEmailRequest(
                Arrays.asList("first@example.com", "second@example.com"), "Hello", "Body of the email"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(JsonPath.<String>read(response.getBody(), "$.status")).isEqualTo("SENT");
        String messageId = JsonPath.read(response.getBody(), "$.messageId");
        assertThat(UUID.fromString(messageId)).isNotNull();

        ArgumentCaptor<SmtpEmail> captor = ArgumentCaptor.forClass(SmtpEmail.class);
        verify(smtpHandler).post(captor.capture());
        SmtpEmail posted = captor.getValue();
        assertThat(posted.adrs).containsExactly("first@example.com", "second@example.com");
        assertThat(posted.subject).isEqualTo("Hello");
        assertThat(posted.content).isEqualTo("Body of the email");
        // Credentials come from configuration (src/test/resources/application-test.yml).
        assertThat(posted.username).isEqualTo("test-user");
        assertThat(posted.password).isEqualTo("test-password");
    }

    @Test
    @DisplayName("stores the email so its status can be looked up afterwards")
    void exposesStatusOfASentEmail() {
        String messageId = JsonPath.read(post(validRequest()).getBody(), "$.messageId");

        ResponseEntity<String> status = restTemplate.getForEntity(ENDPOINT + "/" + messageId, String.class);

        assertThat(status.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JsonPath.<String>read(status.getBody(), "$.status")).isEqualTo("SENT");
        assertThat(JsonPath.<Integer>read(status.getBody(), "$.attempts")).isEqualTo(1);
    }

    @Test
    @DisplayName("keeps a failed email pending instead of losing it")
    void keepsFailedEmailPending() {
        doThrow(new IllegalStateException("connection refused")).when(smtpHandler).post(any(SmtpEmail.class));

        ResponseEntity<String> response = post(validRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(JsonPath.<String>read(response.getBody(), "$.status")).isEqualTo("PENDING");

        String messageId = JsonPath.read(response.getBody(), "$.messageId");
        ResponseEntity<String> status = restTemplate.getForEntity(ENDPOINT + "/" + messageId, String.class);
        assertThat(JsonPath.<String>read(status.getBody(), "$.status")).isEqualTo("PENDING");
        assertThat(JsonPath.<Integer>read(status.getBody(), "$.attempts")).isEqualTo(1);
        assertThat(JsonPath.<String>read(status.getBody(), "$.lastError")).contains("connection refused");
    }

    @Test
    @DisplayName("retries only the sending - the client never submits the email again")
    void retriesSendingOfAStoredEmail() {
        doThrow(new IllegalStateException("connection refused")).when(smtpHandler).post(any(SmtpEmail.class));
        String messageId = JsonPath.read(post(validRequest()).getBody(), "$.messageId");

        // The transport recovers; the retry sweep re-sends the stored payload.
        doNothing().when(smtpHandler).post(any(SmtpEmail.class));
        retryScheduler.retryDueMessages();

        ResponseEntity<String> status = restTemplate.getForEntity(ENDPOINT + "/" + messageId, String.class);
        assertThat(JsonPath.<String>read(status.getBody(), "$.status")).isEqualTo("SENT");
        assertThat(JsonPath.<Integer>read(status.getBody(), "$.attempts")).isEqualTo(2);

        ArgumentCaptor<SmtpEmail> captor = ArgumentCaptor.forClass(SmtpEmail.class);
        verify(smtpHandler, times(2)).post(captor.capture());
        assertThat(captor.getValue().subject).isEqualTo("Hello");
        assertThat(captor.getValue().content).isEqualTo("Body of the email");
    }

    @Test
    @DisplayName("gives up after the configured number of attempts")
    void givesUpAfterMaxAttempts() {
        doThrow(new IllegalStateException("connection refused")).when(smtpHandler).post(any(SmtpEmail.class));
        String messageId = JsonPath.read(post(validRequest()).getBody(), "$.messageId");

        // Test profile allows three attempts in total; two sweeps use the rest.
        retryScheduler.retryDueMessages();
        retryScheduler.retryDueMessages();

        ResponseEntity<String> status = restTemplate.getForEntity(ENDPOINT + "/" + messageId, String.class);
        assertThat(JsonPath.<String>read(status.getBody(), "$.status")).isEqualTo("FAILED");
        assertThat(JsonPath.<Integer>read(status.getBody(), "$.attempts")).isEqualTo(3);

        // A settled message is not picked up again.
        retryScheduler.retryDueMessages();
        verify(smtpHandler, times(3)).post(any(SmtpEmail.class));
    }

    @Test
    @DisplayName("returns 400 and stores nothing for an invalid request")
    void rejectsInvalidRequest() {
        ResponseEntity<String> response = post(new SendEmailRequest(
                Collections.singletonList("someone@example.com"), "  ", "Content"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(JsonPath.<Integer>read(response.getBody(), "$.status")).isEqualTo(400);
        assertThat(JsonPath.<String>read(response.getBody(), "$.violations[0].field")).isEqualTo("subject");
        assertThat(JsonPath.<String>read(response.getBody(), "$.path")).isEqualTo(ENDPOINT);
        verify(smtpHandler, never()).post(any(SmtpEmail.class));
        assertThat(repository.count()).isZero();
    }

    @Test
    @DisplayName("returns 404 for an unknown message id")
    void rejectsUnknownMessageId() {
        ResponseEntity<String> response = restTemplate.getForEntity(ENDPOINT + "/unknown-id", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(JsonPath.<String>read(response.getBody(), "$.message")).isEqualTo("No such email");
    }

    @Test
    @DisplayName("returns 400 for an unparsable body")
    void rejectsUnparsableBody() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<String> response = restTemplate.exchange(ENDPOINT, HttpMethod.POST,
                new HttpEntity<>("{ not json }", headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(JsonPath.<String>read(response.getBody(), "$.message")).isEqualTo("Malformed request body");
    }

    @Test
    @DisplayName("returns 415 for an unsupported content type")
    void rejectsUnsupportedMediaType() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN);

        ResponseEntity<String> response = restTemplate.exchange(ENDPOINT, HttpMethod.POST,
                new HttpEntity<>("plain text", headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        verify(smtpHandler, never()).post(any(SmtpEmail.class));
    }

    @Test
    @DisplayName("returns 405 for a method the endpoint does not support")
    void rejectsUnsupportedMethod() {
        ResponseEntity<String> response = restTemplate.exchange(ENDPOINT, HttpMethod.PUT,
                new HttpEntity<>(validRequest()), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(JsonPath.<String>read(response.getBody(), "$.message"))
                .isEqualTo("Method not allowed for this resource");
    }

    @Test
    @DisplayName("returns 404 for an unknown path")
    void rejectsUnknownPath() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/does-not-exist", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("the same idempotency key sends exactly one email")
    void deduplicatesRepeatedSubmissions() {
        ResponseEntity<String> first = post(validRequest(), "key-1");
        ResponseEntity<String> second = post(validRequest(), "key-1");

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JsonPath.<String>read(second.getBody(), "$.messageId"))
                .isEqualTo(JsonPath.<String>read(first.getBody(), "$.messageId"));

        verify(smtpHandler, times(1)).post(any(SmtpEmail.class));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("a repeat of a failed submission does not send again either")
    void deduplicatesEvenWhenTheFirstAttemptFailed() {
        doThrow(new IllegalStateException("connection refused")).when(smtpHandler).post(any(SmtpEmail.class));

        ResponseEntity<String> first = post(validRequest(), "key-1");
        ResponseEntity<String> second = post(validRequest(), "key-1");

        assertThat(JsonPath.<String>read(first.getBody(), "$.status")).isEqualTo("PENDING");
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JsonPath.<String>read(second.getBody(), "$.status")).isEqualTo("PENDING");
        verify(smtpHandler, times(1)).post(any(SmtpEmail.class));
    }

    @Test
    @DisplayName("reusing a key for a different email is rejected with 409")
    void rejectsKeyReuseForADifferentEmail() {
        post(validRequest(), "key-1");

        ResponseEntity<String> conflict = post(new SendEmailRequest(
                Collections.singletonList("someone@example.com"), "Different", "Body of the email"), "key-1");

        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(JsonPath.<String>read(conflict.getBody(), "$.message"))
                .isEqualTo("This Idempotency-Key was already used for a different email");
        verify(smtpHandler, times(1)).post(any(SmtpEmail.class));
    }

    @Test
    @DisplayName("without a key every submission is a new email")
    void sendsEveryKeylessSubmission() {
        post(validRequest());
        post(validRequest());

        verify(smtpHandler, times(2)).post(any(SmtpEmail.class));
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("a manual retry re-sends an email that had given up")
    void manualRetryResendsAFailedEmail() {
        doThrow(new IllegalStateException("connection refused")).when(smtpHandler).post(any(SmtpEmail.class));
        String messageId = JsonPath.read(post(validRequest()).getBody(), "$.messageId");
        retryScheduler.retryDueMessages();
        retryScheduler.retryDueMessages();
        assertThat(statusOf(messageId)).isEqualTo("FAILED");

        doNothing().when(smtpHandler).post(any(SmtpEmail.class));
        ResponseEntity<String> retried = restTemplate.postForEntity(ENDPOINT + "/" + messageId + "/retry", null,
                String.class);

        assertThat(retried.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JsonPath.<String>read(retried.getBody(), "$.status")).isEqualTo("SENT");
        assertThat(JsonPath.<Integer>read(retried.getBody(), "$.attempts")).isEqualTo(4);
    }

    @Test
    @DisplayName("a manual retry of a delivered email is rejected with 409")
    void rejectsManualRetryOfDeliveredEmail() {
        String messageId = JsonPath.read(post(validRequest()).getBody(), "$.messageId");

        ResponseEntity<String> retried = restTemplate.postForEntity(ENDPOINT + "/" + messageId + "/retry", null,
                String.class);

        assertThat(retried.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(smtpHandler, times(1)).post(any(SmtpEmail.class));
    }

    @Test
    @DisplayName("two concurrent requests with one key still send a single email")
    void deduplicatesConcurrentSubmissions() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<ResponseEntity<String>> submit = () -> {
                start.await();
                return post(validRequest(), "key-race");
            };
            Future<ResponseEntity<String>> first = pool.submit(submit);
            Future<ResponseEntity<String>> second = pool.submit(submit);
            start.countDown();

            String firstId = JsonPath.read(first.get(10, TimeUnit.SECONDS).getBody(), "$.messageId");
            String secondId = JsonPath.read(second.get(10, TimeUnit.SECONDS).getBody(), "$.messageId");

            // Whichever request loses the race adopts the winner's message.
            assertThat(firstId).isEqualTo(secondId);
            assertThat(repository.count()).isEqualTo(1);
            verify(smtpHandler, times(1)).post(any(SmtpEmail.class));
        } finally {
            pool.shutdownNow();
        }
    }

    private String statusOf(String messageId) {
        return JsonPath.read(restTemplate.getForEntity(ENDPOINT + "/" + messageId, String.class).getBody(),
                "$.status");
    }

    private ResponseEntity<String> post(SendEmailRequest request, String idempotencyKey) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Idempotency-Key", idempotencyKey);
        return restTemplate.exchange(ENDPOINT, HttpMethod.POST, new HttpEntity<>(request, headers), String.class);
    }

    private static SendEmailRequest validRequest() {
        return new SendEmailRequest(Collections.singletonList("someone@example.com"), "Hello", "Body of the email");
    }

    private ResponseEntity<String> post(SendEmailRequest request) {
        return restTemplate.postForEntity(ENDPOINT, request, String.class);
    }
}
