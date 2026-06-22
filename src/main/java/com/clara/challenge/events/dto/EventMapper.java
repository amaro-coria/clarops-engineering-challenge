package com.clara.challenge.events.dto;

import com.clara.challenge.events.EventRecord;
import com.clara.challenge.events.TraceState;
import com.clara.challenge.events.TraceStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Maps between transport DTOs and persistence entities. */
@Mapper(componentModel = "spring")
public interface EventMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "receivedAt", ignore = true)
  @Mapping(target = "finalEvent", source = "finalEvent", defaultValue = "false")
  EventRecord toEntity(IngestEventRequest request);

  @Mapping(target = "status", source = "resolvedStatus")
  TraceStatusResponse toResponse(TraceState state, TraceStatus resolvedStatus);

  EventSummaryResponse toSummary(EventRecord event);
}
