package com.effcode.clean.me.rest.controller;

import com.effcode.clean.me.rest.service.EmailHandler;
import com.effcode.clean.me.rest.contract.enums.EmailDeliveryStatus;
import com.effcode.clean.me.rest.contract.EmailStatusResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmailController.class)
class EmailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmailHandler emailHandler;

    @Test
    void sendsValidRequestsWithoutAuthentication() throws Exception {
        when(emailHandler.send(any(), any())).thenReturn(new EmailStatusResponse("email-1", EmailDeliveryStatus.QUEUED));

        mockMvc.perform(post("/v1/emails")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest()))
                .andExpect(status().isAccepted())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.id").value("email-1"))
                .andExpect(jsonPath("$.status").value("QUEUED"));

        verify(emailHandler).send(any(), any());
    }

    @Test
    void rejectsInvalidRequests() throws Exception {
        mockMvc.perform(post("/v1/emails")
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receivers\":[],\"subject\":\"\",\"body\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresAnIdempotencyKey() throws Exception {
        mockMvc.perform(post("/v1/emails")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAnOversizedIdempotencyKey() throws Exception {
        mockMvc.perform(post("/v1/emails")
                        .header("Idempotency-Key", "a".repeat(129))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsTheEmailStatus() throws Exception {
        when(emailHandler.status("email-1"))
                .thenReturn(Optional.of(new EmailStatusResponse("email-1", EmailDeliveryStatus.DELIVERED)));

        mockMvc.perform(get("/v1/emails/email-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));
    }

    @Test
    void returnsNotFoundForAnUnknownEmailStatus() throws Exception {
        when(emailHandler.status("missing-email")).thenReturn(Optional.empty());

        mockMvc.perform(get("/v1/emails/missing-email"))
                .andExpect(status().isNotFound());
    }

    private static String validRequest() {
        return """
                {
                  "receivers": ["receiver@example.com"],
                  "subject": "subject",
                  "body": "content"
                }
                """;
    }
}
