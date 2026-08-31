package com.effcode.clean.me.rest.config;

import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * API key authentication settings bound from {@code api.security.*} properties.
 */
@ConfigurationProperties(prefix = "api.security")
public class ApiSecurityProperties {

  private boolean enabled = true;

  private List<String> apiKeys = new ArrayList<>();

  private List<String> permittedPathPrefixes = new ArrayList<>();

  @PostConstruct
  void validateApiKeyConfig() {
    if (enabled && apiKeys.stream().noneMatch(this::isConfiguredApiKey)) {
      throw new IllegalStateException("api.security.api-keys must be configured when api.security.enabled is true");
    }
  }

  public boolean isEnabled() {
    return enabled;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public List<String> getApiKeys() {
    return new ArrayList<>(apiKeys);
  }

  public void setApiKeys(List<String> apiKeys) {
    this.apiKeys = apiKeys;
  }

  public List<String> getPermittedPathPrefixes() {
    return new ArrayList<>(permittedPathPrefixes);
  }

  public void setPermittedPathPrefixes(List<String> permittedPathPrefixes) {
    this.permittedPathPrefixes = permittedPathPrefixes;
  }

  public boolean isPermittedPath(String path) {
    return permittedPathPrefixes.stream()
        .filter(prefix -> prefix != null && !prefix.isBlank())
        .anyMatch(path::startsWith);
  }

  private boolean isConfiguredApiKey(String key) {
    return key != null && !key.isBlank();
  }

}
