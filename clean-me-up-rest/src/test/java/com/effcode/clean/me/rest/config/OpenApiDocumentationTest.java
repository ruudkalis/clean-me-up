package com.effcode.clean.me.rest.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiDocumentationTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void openApi_whenRequested_describesEmailEndpointAndApiKeySecurity() throws Exception {
    mockMvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.info.title").value("Clean Me Up REST API"))
        .andExpect(jsonPath("$.paths['/api/v1/emails'].post").exists())
        .andExpect(jsonPath("$.components.securitySchemes.apiKey.type").value("apiKey"))
        .andExpect(jsonPath("$.components.securitySchemes.apiKey.name").value("X-API-Key"));
  }

}
