package com.clara.challenge.config;

import org.hibernate.type.descriptor.WrapperOptions;
import org.hibernate.type.descriptor.java.JavaType;
import org.hibernate.type.format.FormatMapper;
import tools.jackson.databind.ObjectMapper;

/**
 * Bridges Hibernate JSON mapping to Jackson 3. Hibernate's bundled mapper targets Jackson 2, which
 * is absent on a Spring Boot 4 classpath, so this maps {@code jsonb} columns using the Jackson 3
 * ObjectMapper instead.
 */
public class Jackson3JsonFormatMapper implements FormatMapper {

  private final ObjectMapper objectMapper;

  public Jackson3JsonFormatMapper(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public <T> T fromString(CharSequence charSequence, JavaType<T> javaType, WrapperOptions options) {
    return objectMapper.readValue(
        charSequence.toString(), objectMapper.constructType(javaType.getJavaType()));
  }

  @Override
  public <T> String toString(T value, JavaType<T> javaType, WrapperOptions options) {
    return objectMapper.writeValueAsString(value);
  }
}
