package com.clara.challenge.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  OpenAPI watchdogOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Distributed Event Watchdog API")
                .description(
                    "Ingest distributed events and query trace status with TTL expiration.")
                .version("0.0.1"));
  }
}
