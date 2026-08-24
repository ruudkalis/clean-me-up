package com.effcode.clean.me.rest.email.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.domain.EmailDeliveryException;
import com.effcode.clean.me.rest.email.domain.EmailService;

@WebMvcTest(EmailController.class)
class EmailControllerTest {

    private static final String ENDPOINT = "/api/v1/email";
    private static final String VALID_BODY =
            "{\"addresses\":[\"user@example.com\"],\"subject\":\"Subject\",\"content\":\"Body\"}";
    private static final String INVALID_ADDRESS_BODY =
            "{\"addresses\":[\"not-an-email\"],\"subject\":\"Subject\",\"content\":\"Body\"}";
    private static final String INVALID_SUBJECT_BODY =
            "{\"addresses\":[\"user@example.com\"],\"subject\":\"\",\"content\":\"Body\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailService emailService;

    @Test
    void validRequestReturns202() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
                .andExpect(status().isAccepted());
    }

    @Test
    void invalidEmailAddressReturns400() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(INVALID_ADDRESS_BODY))
                .andExpect(status().isBadRequest());
    }

    @Test
    void blankSubjectReturns400() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(INVALID_SUBJECT_BODY))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emailDeliveryExceptionMapsToBadGateway() throws Exception {
        doThrow(new EmailDeliveryException("smtp unavailable"))
                .when(emailService).send(any(Email.class));

        mockMvc.perform(post(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
                .andExpect(status().isBadGateway());
    }
}
