package com.effcode.clean.me.rest.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.filter.OncePerRequestFilter;

import com.effcode.clean.me.rest.config.ApiSecurityProperties;

import tools.jackson.databind.json.JsonMapper;

/**
 * Servlet filter that validates the {@link #API_KEY_HEADER} on protected paths.
 */
public class ApiKeyAuthFilter extends OncePerRequestFilter {

  public static final String API_KEY_HEADER = "X-API-Key";

  private static final Logger log = LoggerFactory.getLogger(ApiKeyAuthFilter.class);

  private final ApiSecurityProperties securityProperties;
  private final JsonMapper jsonMapper;

  public ApiKeyAuthFilter(ApiSecurityProperties securityProperties, JsonMapper jsonMapper) {
    this.securityProperties = securityProperties;
    this.jsonMapper = jsonMapper;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return securityProperties.isPermittedPath(request.getRequestURI());
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    if (!securityProperties.isEnabled()) {
      filterChain.doFilter(request, response);
      return;
    }

    String providedKey = request.getHeader(API_KEY_HEADER);
    if (!matchesAny(providedKey, securityProperties.getApiKeys())) {
      log.warn("API key rejected");
      writeUnauthorized(response);
      return;
    }

    filterChain.doFilter(request, response);
  }

  private boolean matchesAny(String provided, List<String> expectedKeys) {
    if (provided == null) {
      return false;
    }
    byte[] providedBytes = provided.getBytes(StandardCharsets.UTF_8);
    for (String expected : expectedKeys) {
      if (!isConfigured(expected)) {
        continue;
      }
      byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
      if (providedBytes.length == expectedBytes.length
          && MessageDigest.isEqual(providedBytes, expectedBytes)) {
        return true;
      }
    }
    return false;
  }

  private boolean isConfigured(String key) {
    return key != null && !key.isBlank();
  }

  private void writeUnauthorized(HttpServletResponse response) throws IOException {
    ProblemDetail body = ProblemDetail.forStatusAndDetail(
        HttpStatus.UNAUTHORIZED,
        "Invalid or missing API key.");
    body.setTitle("Unauthorized");

    response.setStatus(HttpStatus.UNAUTHORIZED.value());
    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    jsonMapper.writeValue(response.getOutputStream(), body);
  }

}
