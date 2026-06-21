package com.clara.challenge.events;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Current projected state of a distributed flow, keyed by traceId. */
@Getter
@Setter
@Entity
@Table(schema = "clarops_challenge_schema", name = "trace_state")
public class TraceState {

  @Id
  @Column(name = "trace_id")
  private String traceId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TraceStatus status;

  @Column(name = "last_event_name", nullable = false)
  private String lastEventName;

  @Enumerated(EnumType.STRING)
  @Column(name = "last_event_result", nullable = false)
  private EventResult lastEventResult;

  @Column(name = "next_expected_event")
  private String nextExpectedEvent;

  @Column(name = "next_expected_before")
  private Instant nextExpectedBefore;

  @Column(name = "events_received", nullable = false)
  private int eventsReceived;

  @Column(nullable = false)
  private boolean completed;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
