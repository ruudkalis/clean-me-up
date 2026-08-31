package com.effcode.clean.me.rest.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.effcode.clean.me.rest.config.ApiSecurityProperties;

import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class ApiKeyAuthFilterTest {

  private static final String VALID_KEY = "test-api-key";

  @Mock
  private HttpServletRequest request;

  @Mock
  private FilterChain filterChain;

  private ApiSecurityProperties securityProperties;
  private ApiKeyAuthFilter filter;
  private MockHttpServletResponse response;

  @BeforeEach
  void setUp() {
    securityProperties = new ApiSecurityProperties();
    securityProperties.setEnabled(true);
    securityProperties.setApiKeys(List.of(VALID_KEY, "alternate-key"));
    securityProperties.setPermittedPathPrefixes(List.of("/v3/api-docs", "/swagger-ui"));
    filter = new ApiKeyAuthFilter(securityProperties, JsonMapper.builder().build());
    response = new MockHttpServletResponse();
  }

  @Test
  void apiKeyAuthFilter_whenSecurityDisabled_allowsRequestThrough() throws Exception {
    securityProperties.setEnabled(false);

    filter.doFilterInternal(request, response, filterChain);

    verify(filterChain).doFilter(request, response);
    assertThat(response.getStatus()).isEqualTo(200);
  }

  @Test
  void apiKeyAuthFilter_whenApiKeyValid_allowsRequestThrough() throws Exception {
    when(request.getHeader(ApiKeyAuthFilter.API_KEY_HEADER)).thenReturn(VALID_KEY);

    filter.doFilterInternal(request, response, filterChain);

    verify(filterChain).doFilter(request, response);
  }

  @Test
  void apiKeyAuthFilter_whenAlternateApiKeyValid_allowsRequestThrough() throws Exception {
    when(request.getHeader(ApiKeyAuthFilter.API_KEY_HEADER)).thenReturn("alternate-key");

    filter.doFilterInternal(request, response, filterChain);

    verify(filterChain).doFilter(request, response);
  }

  @Test
  void apiKeyAuthFilter_whenApiKeyMissing_rejectsWithUnauthorized() throws Exception {
    when(request.getHeader(ApiKeyAuthFilter.API_KEY_HEADER)).thenReturn(null);

    filter.doFilterInternal(request, response, filterChain);

    verify(filterChain, never()).doFilter(any(), any());
    assertThat(response.getStatus()).isEqualTo(401);
    assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    assertThat(response.getContentAsString()).contains("\"title\":\"Unauthorized\"");
    assertThat(response.getContentAsString()).doesNotContain(VALID_KEY);
  }

  @Test
  void apiKeyAuthFilter_whenOpenApiPath_skipsAuthentication() throws Exception {
    MockHttpServletRequest openApiRequest = new MockHttpServletRequest("GET", "/v3/api-docs");

    filter.doFilter(openApiRequest, response, filterChain);

    verify(filterChain).doFilter(openApiRequest, response);
  }

  @Test
  void apiKeyAuthFilter_whenApiKeyInvalid_rejectsWithUnauthorized() throws Exception {
    when(request.getHeader(ApiKeyAuthFilter.API_KEY_HEADER)).thenReturn("wrong-key");

    filter.doFilterInternal(request, response, filterChain);

    verify(filterChain, never()).doFilter(any(), any());
    assertThat(response.getStatus()).isEqualTo(401);
  }

}
