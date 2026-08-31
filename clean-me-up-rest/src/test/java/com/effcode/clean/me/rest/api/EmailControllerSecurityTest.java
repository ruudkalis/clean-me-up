package com.effcode.clean.me.rest.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.effcode.clean.me.rest.api.dto.EmailRequest;
import com.effcode.clean.me.rest.config.ApiSecurityProperties;
import com.effcode.clean.me.rest.error.GlobalExceptionHandler;
import com.effcode.clean.me.rest.security.ApiKeyAuthFilter;
import com.effcode.clean.me.rest.security.SecurityConfiguration;
import com.effcode.clean.me.rest.service.EmailService;

import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(EmailController.class)
@Import({GlobalExceptionHandler.class, SecurityConfiguration.class})
@EnableConfigurationProperties(ApiSecurityProperties.class)
@TestPropertySource(properties = {
    "api.security.enabled=true",
    "api.security.api-keys=test-api-key,alternate-key"
})
class EmailControllerSecurityTest {

  private static final String API_KEY = "test-api-key";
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
  void sendEmail_whenApiKeyMissing_returnsUnauthorized() throws Exception {
    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(requestJson()))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Unauthorized"))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.detail").value("Invalid or missing API key."));

    verifyNoInteractions(emailService);
  }

  @Test
  void sendEmail_whenApiKeyInvalid_returnsUnauthorized() throws Exception {
    mockMvc.perform(post("/api/v1/emails")
            .header(ApiKeyAuthFilter.API_KEY_HEADER, "wrong-key")
            .contentType(APPLICATION_JSON)
            .content(requestJson()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.title").value("Unauthorized"));

    verifyNoInteractions(emailService);
  }

  @Test
  void sendEmail_whenApiKeyValid_returnsCreated() throws Exception {
    mockMvc.perform(post("/api/v1/emails")
            .header(ApiKeyAuthFilter.API_KEY_HEADER, API_KEY)
            .contentType(APPLICATION_JSON)
            .content(requestJson()))
        .andExpect(status().isCreated());

    verify(emailService).send(eq(ADDRESS), eq(SUBJECT), eq(CONTENT));
  }

  private String requestJson() {
    return jsonMapper.writeValueAsString(new EmailRequest(ADDRESS, SUBJECT, CONTENT));
  }

}
