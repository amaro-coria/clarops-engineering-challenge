package com.clara.challenge.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the core state machine.
 *
 * <p>Standard: method names follow shouldBehavior_whenCondition, one business rule per test,
 * Arrange/Act/Assert. No Spring wiring: the resolver is exercised directly.
 */
class TraceStatusResolverTest {

  private static final Instant T0 = Instant.parse("2026-06-15T10:00:00Z");

  private TraceStatusResolver resolver;

  @BeforeEach
  void setUp() {
    resolver = new TraceStatusResolver();
  }

  // ---- applyEvent: first event ----

  @Test
  void shouldStartTrace_whenFirstEventHasNoNextAndIsNotFinal() {
    TraceState state = newState();
    EventRecord event = event("APPLICATION_RECEIVED", EventResult.SUCCESS, null, null, false, T0);

    resolver.applyEvent(state, event);

    assertThat(state.getStatus()).isEqualTo(TraceStatus.STARTED);
    assertThat(state.getNextExpectedEvent()).isNull();
    assertThat(state.getEventsReceived()).isEqualTo(1);
  }

  @Test
  void shouldWait_whenEventDefinesNextExpectedEventAndTtl() {
    TraceState state = newState();
    EventRecord event =
        event("APPLICATION_RECEIVED", EventResult.SUCCESS, "RULES_EVALUATED", 120, false, T0);

    resolver.applyEvent(state, event);

    assertThat(state.getStatus()).isEqualTo(TraceStatus.WAITING_OTHER_EVENT);
    assertThat(state.getNextExpectedEvent()).isEqualTo("RULES_EVALUATED");
    assertThat(state.getNextExpectedBefore()).isEqualTo(T0.plusSeconds(120));
  }

  @Test
  void shouldComplete_whenFirstEventIsFinal() {
    TraceState state = newState();
    EventRecord event = event("APPLICATION_DONE", EventResult.SUCCESS, null, null, true, T0);

    resolver.applyEvent(state, event);

    assertThat(state.getStatus()).isEqualTo(TraceStatus.COMPLETED);
    assertThat(state.isCompleted()).isTrue();
  }

  // ---- applyEvent: transitions while waiting ----

  @Test
  void shouldAdvance_whenExpectedEventArrivesOnTime() {
    TraceState state = waitingState("RULES_EVALUATED", T0.plusSeconds(120));
    EventRecord event =
        event(
            "RULES_EVALUATED", EventResult.SUCCESS, "DECISION_MADE", 60, false, T0.plusSeconds(60));

    resolver.applyEvent(state, event);

    assertThat(state.getStatus()).isEqualTo(TraceStatus.WAITING_OTHER_EVENT);
    assertThat(state.getNextExpectedEvent()).isEqualTo("DECISION_MADE");
    assertThat(state.getLastEventName()).isEqualTo("RULES_EVALUATED");
  }

  @Test
  void shouldKeepWaiting_whenUnexpectedEventArrivesWhileWaiting() {
    TraceState state = waitingState("RULES_EVALUATED", T0.plusSeconds(120));
    EventRecord event =
        event("SOMETHING_ELSE", EventResult.SUCCESS, null, null, false, T0.plusSeconds(30));

    resolver.applyEvent(state, event);

    assertThat(state.getStatus()).isEqualTo(TraceStatus.WAITING_OTHER_EVENT);
    assertThat(state.getNextExpectedEvent()).isEqualTo("RULES_EVALUATED");
    assertThat(state.getLastEventName()).isEqualTo("APPLICATION_RECEIVED");
    assertThat(state.getEventsReceived()).isEqualTo(1);
  }

  @Test
  void shouldNotAdvance_whenExpectedEventArrivesAfterDeadline() {
    TraceState state = waitingState("RULES_EVALUATED", T0.plusSeconds(120));
    EventRecord event =
        event("RULES_EVALUATED", EventResult.SUCCESS, null, null, false, T0.plusSeconds(200));

    resolver.applyEvent(state, event);

    assertThat(state.getStatus()).isEqualTo(TraceStatus.WAITING_OTHER_EVENT);
    assertThat(state.getNextExpectedEvent()).isEqualTo("RULES_EVALUATED");
    assertThat(state.getEventsReceived()).isEqualTo(1);
  }

  // ---- applyEvent: result and terminal behavior ----

  @Test
  void shouldAdvance_whenErrorResultEventDefinesNextEvent() {
    TraceState state = newState();
    EventRecord event = event("RULES_EVALUATED", EventResult.ERROR, "MANUAL_REVIEW", 90, false, T0);

    resolver.applyEvent(state, event);

    assertThat(state.getStatus()).isEqualTo(TraceStatus.WAITING_OTHER_EVENT);
    assertThat(state.getLastEventResult()).isEqualTo(EventResult.ERROR);
  }

  @Test
  void shouldComplete_whenFinalEventResultIsError() {
    TraceState state = waitingState("RULES_EVALUATED", T0.plusSeconds(120));
    EventRecord event =
        event("RULES_EVALUATED", EventResult.ERROR, null, null, true, T0.plusSeconds(30));

    resolver.applyEvent(state, event);

    assertThat(state.getStatus()).isEqualTo(TraceStatus.COMPLETED);
    assertThat(state.getLastEventResult()).isEqualTo(EventResult.ERROR);
  }

  @Test
  void shouldRecordWithoutChangingStatus_whenEventArrivesAfterCompletion() {
    TraceState state = newState();
    resolver.applyEvent(state, event("DONE", EventResult.SUCCESS, null, null, true, T0));

    resolver.applyEvent(
        state, event("LATE", EventResult.SUCCESS, "NEXT", 60, false, T0.plusSeconds(10)));

    assertThat(state.getStatus()).isEqualTo(TraceStatus.COMPLETED);
    assertThat(state.getEventsReceived()).isEqualTo(2);
  }

  // ---- resolveEffectiveStatus: lazy TTL on read ----

  @Test
  void shouldReportExpired_whenWaitingPastDeadline() {
    TraceState state = waitingState("RULES_EVALUATED", T0.plusSeconds(120));

    TraceStatus effective = resolver.resolveEffectiveStatus(state, T0.plusSeconds(121));

    assertThat(effective).isEqualTo(TraceStatus.TTL_EXPIRED_FOR_EVENT);
  }

  @Test
  void shouldReportWaiting_whenWaitingBeforeDeadline() {
    TraceState state = waitingState("RULES_EVALUATED", T0.plusSeconds(120));

    TraceStatus effective = resolver.resolveEffectiveStatus(state, T0.plusSeconds(119));

    assertThat(effective).isEqualTo(TraceStatus.WAITING_OTHER_EVENT);
  }

  @Test
  void shouldReportStoredStatus_whenTraceIsCompleted() {
    TraceState state = newState();
    resolver.applyEvent(state, event("DONE", EventResult.SUCCESS, null, null, true, T0));

    TraceStatus effective = resolver.resolveEffectiveStatus(state, T0.plusSeconds(10_000));

    assertThat(effective).isEqualTo(TraceStatus.COMPLETED);
  }

  // ---- helpers ----

  private TraceState newState() {
    TraceState state = new TraceState();
    state.setTraceId("trace-123");
    state.setEventsReceived(0);
    state.setCompleted(false);
    return state;
  }

  private TraceState waitingState(String expected, Instant deadline) {
    TraceState state = newState();
    state.setStatus(TraceStatus.WAITING_OTHER_EVENT);
    state.setLastEventName("APPLICATION_RECEIVED");
    state.setLastEventResult(EventResult.SUCCESS);
    state.setNextExpectedEvent(expected);
    state.setNextExpectedBefore(deadline);
    state.setEventsReceived(0);
    return state;
  }

  private EventRecord event(
      String name,
      EventResult result,
      String nextExpected,
      Integer ttl,
      boolean finalEvent,
      Instant occurredAt) {
    EventRecord event = new EventRecord();
    event.setEventName(name);
    event.setResult(result);
    event.setNextExpectedEvent(nextExpected);
    event.setNextEventTtlSeconds(ttl);
    event.setFinalEvent(finalEvent);
    event.setOccurredAt(occurredAt);
    return event;
  }
}
