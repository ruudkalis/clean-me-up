package com.effcode.clean.me.rest.config;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.AssertTrue;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "api.security")
public class ApiSecurityProperties {

  private boolean enabled = true;

  private List<String> apiKeys = new ArrayList<>();

  @AssertTrue(message = "api.security.api-keys must be configured when api.security.enabled is true")
  public boolean isSecurityConfigurationValid() {
    if (!enabled) {
      return true;
    }
    return apiKeys.stream().anyMatch(key -> key != null && !key.isBlank());
  }

  public boolean isEnabled() {
    return enabled;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public List<String> getApiKeys() {
    return apiKeys;
  }

  public void setApiKeys(List<String> apiKeys) {
    this.apiKeys = apiKeys;
  }

}
