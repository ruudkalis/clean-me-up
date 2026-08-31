package com.effcode.clean.me.rest.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.effcode.clean.me.rest.security.ApiKeyAuthFilter;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * OpenAPI metadata and API key security scheme for springdoc.
 */
@Configuration
public class OpenApiConfiguration {

  public static final String API_KEY_SCHEME = "apiKey";

  @Bean
  public OpenAPI openApi() {
    return new OpenAPI()
        .info(new Info()
            .title("Clean Me Up REST API")
            .version("v1")
            .description("HTTP API for sending email messages."))
        .components(new Components()
            .addSecuritySchemes(API_KEY_SCHEME, new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER)
                .name(ApiKeyAuthFilter.API_KEY_HEADER)
                .description("API key issued to authorized clients.")))
        .addSecurityItem(new SecurityRequirement().addList(API_KEY_SCHEME));
  }

}
