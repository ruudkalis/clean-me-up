package com.effcode.clean.me.rest.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.effcode.clean.me.rest.api.dto.EmailRequest;
import com.effcode.clean.me.rest.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(EmailController.class)
class EmailControllerTest {

    private static final String ADDRESS = "user@example.com";
    private static final String SUBJECT = "Hello";
    private static final String CONTENT = "Message body";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private EmailService emailService;

    @Test
    void send_validRequest_returnsCreated() throws Exception {
        mockMvc.perform(post("/api/v1/emails")
                        .contentType(APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isCreated());

        verify(emailService).send(eq(ADDRESS), eq(SUBJECT), eq(CONTENT));
    }

    @Test
    void send_malformedJson_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/emails")
                        .contentType(APPLICATION_JSON)
                        .content("{ not-json"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(emailService);
    }

    @Test
    void send_emptyBody_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/emails")
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(emailService);
    }

    private String validRequest(){
        return jsonMapper.writeValueAsString(buildDefaultRequest());
    }

    private EmailRequest buildDefaultRequest() {
        return new EmailRequest(ADDRESS, SUBJECT, CONTENT);
    }

}
