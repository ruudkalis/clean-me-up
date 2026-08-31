package com.effcode.clean.me.rest.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import com.effcode.clean.me.rest.config.ApiSecurityProperties;

import tools.jackson.databind.json.JsonMapper;

class ApiSecurityPropertiesValidationTest {

  private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
      .withUserConfiguration(TestConfig.class)
      .withBean(JsonMapper.class, () -> JsonMapper.builder().build());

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

  @Configuration
  @EnableConfigurationProperties(ApiSecurityProperties.class)
  @Import(SecurityConfiguration.class)
  static class TestConfig {
  }

}
