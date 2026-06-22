package com.clara.challenge.events;

import com.clara.challenge.events.dto.EventSummaryResponse;
import com.clara.challenge.events.dto.IngestEventRequest;
import com.clara.challenge.events.dto.TraceStatusResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class EventController {

  private final EventService eventService;

  @PostMapping("/events")
  @ResponseStatus(HttpStatus.CREATED)
  public TraceStatusResponse ingest(@Valid @RequestBody IngestEventRequest request) {
    return eventService.ingest(request);
  }

  @GetMapping("/traces/{traceId}/status")
  public TraceStatusResponse status(@PathVariable String traceId) {
    return eventService.getStatus(traceId);
  }

  @GetMapping("/events")
  public List<EventSummaryResponse> searchByMetadata(
      @RequestParam String metadataKey, @RequestParam String metadataValue) {
    return eventService.findByMetadata(metadataKey, metadataValue);
  }
}
