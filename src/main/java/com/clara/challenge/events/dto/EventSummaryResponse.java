package com.clara.challenge.events.dto;

import com.clara.challenge.events.EventResult;
import java.time.Instant;
import java.util.Map;

/** Compact view of a stored event, used by the metadata search endpoint. */
public record EventSummaryResponse(
    String eventId,
    String traceId,
    String eventName,
    EventResult result,
    Instant occurredAt,
    Map<String, Object> metadata) {}
