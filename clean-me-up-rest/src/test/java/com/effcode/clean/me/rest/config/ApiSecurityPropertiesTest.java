package com.effcode.clean.me.rest.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class ApiSecurityPropertiesTest {

  private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
      .withUserConfiguration(TestConfig.class);

  @Test
  void apiSecurityProperties_whenSecurityEnabledWithoutApiKey_contextFailsToStart() {
    contextRunner
        .withPropertyValues("api.security.enabled=true", "api.security.api-keys=")
        .run(context -> assertThat(context).hasFailed());
  }

  @Test
  void apiSecurityProperties_whenSecurityDisabledWithoutApiKey_contextStarts() {
    contextRunner
        .withPropertyValues("api.security.enabled=false")
        .run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void apiSecurityProperties_whenKeysConfigured_bindsEnabledAndKeys() {
    contextRunner
        .withPropertyValues(
            "api.security.enabled=true",
            "api.security.api-keys=test-api-key,alternate-key")
        .run(context -> {
          assertThat(context).hasNotFailed();
          ApiSecurityProperties properties = context.getBean(ApiSecurityProperties.class);
          assertThat(properties.isEnabled()).isTrue();
          assertThat(properties.getApiKeys()).containsExactly("test-api-key", "alternate-key");
        });
  }

  @Test
  void apiSecurityProperties_whenPermittedPathsConfigured_bindsPathPrefixes() {
    contextRunner
        .withPropertyValues(
            "api.security.enabled=true",
            "api.security.api-keys=test-api-key",
            "api.security.permitted-path-prefixes=/v3/api-docs,/swagger-ui")
        .run(context -> {
          assertThat(context).hasNotFailed();
          ApiSecurityProperties properties = context.getBean(ApiSecurityProperties.class);
          assertThat(properties.getPermittedPathPrefixes()).containsExactly("/v3/api-docs", "/swagger-ui");
          assertThat(properties.isPermittedPath("/v3/api-docs")).isTrue();
          assertThat(properties.isPermittedPath("/swagger-ui/index.html")).isTrue();
          assertThat(properties.isPermittedPath("/api/v1/emails")).isFalse();
        });
  }

  @Configuration
  @EnableConfigurationProperties(ApiSecurityProperties.class)
  static class TestConfig {
  }

}
