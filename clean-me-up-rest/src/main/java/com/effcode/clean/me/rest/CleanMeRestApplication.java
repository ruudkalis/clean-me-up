package com.effcode.clean.me.rest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

import com.effcode.clean.me.support.SmtpHandler;

@SpringBootApplication
@ConfigurationPropertiesScan("com.effcode.clean.me.rest.config")
public class CleanMeRestApplication {

  @Bean
  public SmtpHandler smtpHandler() {
    return new SmtpHandler();
  }

  static void main(String[] args) {
    SpringApplication.run(CleanMeRestApplication.class, args);
  }

}
