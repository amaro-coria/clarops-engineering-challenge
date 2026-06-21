package com.clara.challenge.events.dto;

import com.clara.challenge.events.EventResult;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Instant;
import java.util.Map;

/** Request body for POST /events. */
public record IngestEventRequest(
    @NotBlank String eventId,
    @NotBlank String traceId,
    @NotBlank String eventName,
    @NotNull EventResult result,
    @NotNull Instant occurredAt,
    String nextExpectedEvent,
    @PositiveOrZero Integer nextEventTtlSeconds,
    Boolean finalEvent,
    Map<String, Object> metadata) {}
