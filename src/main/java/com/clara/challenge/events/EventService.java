package com.clara.challenge.events;

import com.clara.challenge.events.dto.EventMapper;
import com.clara.challenge.events.dto.EventSummaryResponse;
import com.clara.challenge.events.dto.IngestEventRequest;
import com.clara.challenge.events.dto.TraceStatusResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ingests events and answers trace status queries. */
@Service
@RequiredArgsConstructor
public class EventService {

  private final EventRepository eventRepository;
  private final TraceStateRepository traceStateRepository;
  private final TraceStatusResolver resolver;
  private final EventMapper mapper;
  private final Clock clock;

  @Transactional
  public TraceStatusResponse ingest(IngestEventRequest request) {
    Optional<EventRecord> duplicate = eventRepository.findByEventId(request.eventId());
    if (duplicate.isPresent()) {
      // Idempotent: a re-delivered eventId is a no-op that echoes the current state.
      return toResponse(traceStateRepository.findById(duplicate.get().getTraceId()).orElseThrow());
    }

    Instant now = clock.instant();
    TraceState state =
        traceStateRepository
            .findById(request.traceId())
            .orElseGet(() -> newState(request.traceId(), now));

    EventRecord event = mapper.toEntity(request);
    event.setId(UUID.randomUUID());
    event.setReceivedAt(now);

    resolver.applyEvent(state, event);
    state.setUpdatedAt(now);

    // Persist the parent projection before the event so the foreign key is satisfied.
    traceStateRepository.saveAndFlush(state);
    eventRepository.save(event);

    return toResponse(state);
  }

  @Transactional(readOnly = true)
  public TraceStatusResponse getStatus(String traceId) {
    TraceState state =
        traceStateRepository
            .findById(traceId)
            .orElseThrow(() -> new TraceNotFoundException(traceId));
    return toResponse(state);
  }

  @Transactional(readOnly = true)
  public List<EventSummaryResponse> findByMetadata(String key, String value) {
    return eventRepository.findByMetadataField(key, value).stream().map(mapper::toSummary).toList();
  }

  private TraceStatusResponse toResponse(TraceState state) {
    return mapper.toResponse(state, resolver.resolveEffectiveStatus(state, clock.instant()));
  }

  private TraceState newState(String traceId, Instant now) {
    TraceState state = new TraceState();
    state.setTraceId(traceId);
    state.setEventsReceived(0);
    state.setCompleted(false);
    state.setCreatedAt(now);
    state.setUpdatedAt(now);
    return state;
  }
}
