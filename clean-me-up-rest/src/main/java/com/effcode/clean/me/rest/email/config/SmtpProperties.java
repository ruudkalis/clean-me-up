package com.effcode.clean.me.rest.email.config;

import javax.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Externalised SMTP credentials. Values come from the environment so that no
 * secret is hard-coded in the source tree.
 */
@Validated
@ConfigurationProperties(prefix = "email.smtp")
public class SmtpProperties {

    @NotBlank
    private String username;

    @NotBlank
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    /** Keeps the password out of accidental log statements. */
    @Override
    public String toString() {
        return "SmtpProperties [username=" + username + ", password=***]";
    }
}
