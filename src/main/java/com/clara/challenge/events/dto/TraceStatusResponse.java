package com.clara.challenge.events.dto;

import com.clara.challenge.events.EventResult;
import com.clara.challenge.events.TraceStatus;
import java.time.Instant;

/** Response body for the trace status endpoint and event ingestion. */
public record TraceStatusResponse(
    String traceId,
    TraceStatus status,
    String lastEventName,
    EventResult lastEventResult,
    String nextExpectedEvent,
    Instant nextExpectedBefore,
    int eventsReceived) {}
