package com.clara.challenge.config;

import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

/** Registers the Jackson 3 JSON format mapper so Hibernate can read and write {@code jsonb}. */
@Configuration
public class HibernateJsonConfig {

  @Bean
  HibernatePropertiesCustomizer jsonFormatMapperCustomizer(ObjectMapper objectMapper) {
    return properties ->
        properties.put(
            "hibernate.type.json_format_mapper", new Jackson3JsonFormatMapper(objectMapper));
  }
}
