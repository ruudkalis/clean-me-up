package com.effcode.clean.me.rest.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import com.effcode.clean.me.rest.config.ApiSecurityProperties;

import tools.jackson.databind.json.JsonMapper;

/**
 * Registers security-related servlet filters as Spring beans.
 */
@Configuration
public class SecurityConfiguration {

  @Bean
  @Order(1)
  public ApiKeyAuthFilter apiKeyAuthFilter(ApiSecurityProperties securityProperties, JsonMapper jsonMapper) {
    return new ApiKeyAuthFilter(securityProperties, jsonMapper);
  }

}
