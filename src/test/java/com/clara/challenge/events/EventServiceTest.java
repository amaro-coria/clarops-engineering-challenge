package com.clara.challenge.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.clara.challenge.events.dto.EventMapper;
import com.clara.challenge.events.dto.IngestEventRequest;
import com.clara.challenge.events.dto.TraceStatusResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

/** Service-level tests for behavior not owned by the pure resolver (idempotency, not-found). */
class EventServiceTest {

  private static final Instant NOW = Instant.parse("2026-06-15T10:00:00Z");

  private EventRepository eventRepository;
  private TraceStateRepository traceStateRepository;
  private EventService service;

  @BeforeEach
  void setUp() {
    eventRepository = Mockito.mock(EventRepository.class);
    traceStateRepository = Mockito.mock(TraceStateRepository.class);
    EventMapper mapper = Mappers.getMapper(EventMapper.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    service =
        new EventService(
            eventRepository, traceStateRepository, new TraceStatusResolver(), mapper, clock);
  }

  @Test
  void shouldReturnExistingStateWithoutPersisting_whenDuplicateEventIdReceived() {
    EventRecord existing = new EventRecord();
    existing.setEventId("evt-001");
    existing.setTraceId("trace-123");
    when(eventRepository.findByEventId("evt-001")).thenReturn(Optional.of(existing));
    TraceState state = startedState();
    when(traceStateRepository.findById("trace-123")).thenReturn(Optional.of(state));

    TraceStatusResponse response = service.ingest(request("evt-001", "trace-123"));

    assertThat(response.eventsReceived()).isEqualTo(1);
    verify(eventRepository, never()).save(ArgumentMatchers.any());
    verify(traceStateRepository, never()).saveAndFlush(ArgumentMatchers.any());
  }

  @Test
  void shouldThrowNotFound_whenQueryingUnknownTrace() {
    when(traceStateRepository.findById("missing")).thenReturn(Optional.empty());

    org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.getStatus("missing"))
        .isInstanceOf(TraceNotFoundException.class);
  }

  private TraceState startedState() {
    TraceState state = new TraceState();
    state.setTraceId("trace-123");
    state.setStatus(TraceStatus.STARTED);
    state.setLastEventName("APPLICATION_RECEIVED");
    state.setLastEventResult(EventResult.SUCCESS);
    state.setEventsReceived(1);
    state.setCompleted(false);
    return state;
  }

  private IngestEventRequest request(String eventId, String traceId) {
    return new IngestEventRequest(
        eventId,
        traceId,
        "APPLICATION_RECEIVED",
        EventResult.SUCCESS,
        NOW,
        null,
        null,
        false,
        null);
  }
}
