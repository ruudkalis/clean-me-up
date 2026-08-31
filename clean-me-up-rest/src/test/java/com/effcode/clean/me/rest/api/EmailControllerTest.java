package com.effcode.clean.me.rest.api;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.effcode.clean.me.rest.api.dto.EmailRequest;
import com.effcode.clean.me.rest.error.EmailDeliveryException;
import com.effcode.clean.me.rest.error.GlobalExceptionHandler;
import com.effcode.clean.me.rest.service.EmailService;

import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(EmailController.class)
@Import(GlobalExceptionHandler.class)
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
  void sendEmail_whenRequestValid_returnsCreated() throws Exception {
    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(defaultRequest().toJson()))
        .andExpect(status().isCreated());

    verify(emailService).send(eq(ADDRESS), eq(SUBJECT), eq(CONTENT));
  }

  @Test
  void sendEmail_whenSubjectBlank_returnsBadRequestWithValidationError() throws Exception {
    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(defaultRequest().subject("  ").toJson()))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Validation failed"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").value("One or more request fields are invalid."))
        .andExpect(jsonPath("$.errors[?(@.field == 'subject')]").exists());

    verifyNoInteractions(emailService);
  }

  @Test
  void sendEmail_whenEmailInvalid_returnsBadRequestWithValidationError() throws Exception {
    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(defaultRequest().adr("not-an-email").toJson()))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.errors[?(@.field == 'adr')]").exists());

    verifyNoInteractions(emailService);
  }

  @Test
  void sendEmail_whenSubjectTooLong_returnsBadRequestWithValidationError() throws Exception {
    String tooLong = "x".repeat(EmailRequest.MAX_SUBJECT_LENGTH + 1);

    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(defaultRequest().subject(tooLong).toJson()))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.errors[?(@.field == 'subject')]").exists());

    verifyNoInteractions(emailService);
  }

  @Test
  void sendEmail_whenContentTooLong_returnsBadRequestWithValidationError() throws Exception {
    String tooLong = "x".repeat(EmailRequest.MAX_CONTENT_LENGTH + 1);

    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(defaultRequest().content(tooLong).toJson()))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.errors[?(@.field == 'content')]").exists());

    verifyNoInteractions(emailService);
  }

  @Test
  void sendEmail_whenJsonMalformed_returnsBadRequest() throws Exception {
    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content("{ not-json"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Malformed JSON"));

    verifyNoInteractions(emailService);
  }

  @Test
  void sendEmail_whenBodyEmpty_returnsBadRequest() throws Exception {
    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Malformed JSON"));

    verifyNoInteractions(emailService);
  }

  @Test
  void sendEmail_whenSmtpDeliveryFails_returnsBadGateway() throws Exception {
    doThrow(new EmailDeliveryException(new RuntimeException("SMTP connection refused")))
        .when(emailService).send(anyString(), anyString(), anyString());

    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(defaultRequest().toJson()))
        .andExpect(status().isBadGateway())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Email delivery failed"))
        .andExpect(jsonPath("$.status").value(502))
        .andExpect(jsonPath("$.detail").value("Email could not be delivered."));
  }

  @Test
  void sendEmail_whenUnexpectedFailure_returnsInternalServerError() throws Exception {
    doThrow(new RuntimeException("unexpected"))
        .when(emailService).send(anyString(), anyString(), anyString());

    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(defaultRequest().toJson()))
        .andExpect(status().isInternalServerError())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Internal server error"))
        .andExpect(jsonPath("$.status").value(500))
        .andExpect(jsonPath("$.detail").value("An unexpected error occurred."));
  }

  private EmailRequestBuilder defaultRequest() {
    return new EmailRequestBuilder();
  }

  /**
  * Using a builder trades space and a bit of test complexity for better test case readability and intentionality.
  * </p>
  * Uses default, valid values as base.
  * </p>
  * New instance must be built for each test to avoid contamination.
  */
  private class EmailRequestBuilder {

    private String adr = ADDRESS;
    private String subject = SUBJECT;
    private String content = CONTENT;

    EmailRequestBuilder adr(String adr) {
      this.adr = adr;
      return this;
    }

    EmailRequestBuilder subject(String subject) {
      this.subject = subject;
      return this;
    }

    EmailRequestBuilder content(String content) {
      this.content = content;
      return this;
    }

    String toJson() {
      return jsonMapper.writeValueAsString(new EmailRequest(adr, subject, content));
    }
  }

}
