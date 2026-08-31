package com.effcode.clean.me.rest.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class SmtpPropertiesTest {

  private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
      .withUserConfiguration(TestConfig.class);

  @Test
  void smtpProperties_whenCredentialsMissing_contextFailsToStart() {
    contextRunner
        .withPropertyValues("smtp.username=", "smtp.password=")
        .run(context -> assertThat(context).hasFailed());
  }

  @Test
  void smtpProperties_whenCredentialsPresent_bindsUsernameAndPassword() {
    contextRunner
        .withPropertyValues(
            "smtp.username=test-user",
            "smtp.password=test-password")
        .run(context -> {
          assertThat(context).hasNotFailed();
          SmtpProperties properties = context.getBean(SmtpProperties.class);
          assertThat(properties.getUsername()).isEqualTo("test-user");
          assertThat(properties.getPassword()).isEqualTo("test-password");
        });
  }

  @Configuration
  @EnableConfigurationProperties(SmtpProperties.class)
  static class TestConfig {
  }

}
