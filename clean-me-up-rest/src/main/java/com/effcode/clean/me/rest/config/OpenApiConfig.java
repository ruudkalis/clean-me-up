package com.effcode.clean.me.rest.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI cleanMeUpOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Clean Me Up API")
                        .version("v1")
                        .description("API for sending emails through the Clean Me Up SMTP service."));
    }
}
