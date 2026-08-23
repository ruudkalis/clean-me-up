package com.effcode.clean.me.rest.e2e;

import com.effcode.clean.me.rest.contract.enums.EmailDeliveryStatus;
import com.effcode.clean.me.rest.contract.EmailStatusResponse;
import com.effcode.clean.me.rest.contract.SendEmailRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Fail.fail;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "smtp.username=e2e-user",
                "smtp.password=e2e-password"
        })
class EmailWorkflowE2ETest {

    @Autowired
    private TestRestTemplate restTemplate;

    @LocalServerPort
    private int port;

    @Test
    void postsAnEmailIdempotentlyAndReportsSuccessfulDeliveryById() throws Exception {
        var request = new SendEmailRequest(List.of("receiver@example.com"), "E2E subject", "E2E body");

        ResponseEntity<EmailStatusResponse> first = post(request, "email-workflow-key");
        ResponseEntity<EmailStatusResponse> duplicate = post(request, "email-workflow-key");

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(first.getHeaders().getFirst("X-Request-Id")).isNotBlank();
        assertThat(first.getBody()).isNotNull();
        assertThat(first.getBody().status()).isEqualTo(EmailDeliveryStatus.QUEUED);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(duplicate.getBody()).isNotNull();
        assertThat(duplicate.getBody().id()).isEqualTo(first.getBody().id());

        EmailStatusResponse delivered = awaitDelivery(first.getBody().id());

        assertThat(delivered.status()).isEqualTo(EmailDeliveryStatus.DELIVERED);
    }

    private ResponseEntity<EmailStatusResponse> post(SendEmailRequest request, String idempotencyKey) {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Idempotency-Key", idempotencyKey);
        return restTemplate.postForEntity(url("/v1/emails"), new HttpEntity<>(request, headers), EmailStatusResponse.class);
    }

    private EmailStatusResponse awaitDelivery(String id) throws Exception {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(5));
        do {
            ResponseEntity<EmailStatusResponse> response = restTemplate.getForEntity(
                    url("/v1/emails/{id}"), EmailStatusResponse.class, id);
            if (response.getStatusCode().is2xxSuccessful()
                    && response.getBody() != null
                    && response.getBody().status() == EmailDeliveryStatus.DELIVERED) {
                return response.getBody();
            }
            Thread.sleep(25);
        } while (Instant.now().isBefore(deadline));

        fail("Email " + id + " was not delivered within five seconds");
        throw new AssertionError("unreachable");
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
