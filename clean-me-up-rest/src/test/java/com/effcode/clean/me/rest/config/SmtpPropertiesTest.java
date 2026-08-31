package com.effcode.clean.me.rest.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SmtpPropertiesTest {

  @Autowired
  private SmtpProperties smtpProperties;

  @Test
  void loadsCredentialsFromTestProfile() {
    assertThat(smtpProperties.getUsername()).isEqualTo("test-user");
    assertThat(smtpProperties.getPassword()).isEqualTo("test-password");
  }

}
