package com.clara.challenge.events;

import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Pure state-machine for trace projections. Has no persistence or clock state: callers pass the
 * current state, the incoming event, or the query time. TTL deadlines are derived from {@code
 * occurredAt + nextEventTtlSeconds}.
 */
@Component
public class TraceStatusResolver {

  /**
   * Mutates {@code state} to reflect a newly received event. Every received event increments the
   * counter; terminal traces, late arrivals and unexpected events are recorded but do not advance
   * the projection.
   */
  public void applyEvent(TraceState state, EventRecord event) {
    state.setEventsReceived(state.getEventsReceived() + 1);

    if (state.isCompleted()) {
      return;
    }

    boolean waiting = state.getStatus() == TraceStatus.WAITING_OTHER_EVENT;
    boolean arrivedLate =
        waiting
            && state.getNextExpectedBefore() != null
            && event.getOccurredAt().isAfter(state.getNextExpectedBefore());
    if (arrivedLate) {
      // Expected event missed its deadline: a real expiry the read path will report. Do not
      // resurrect the flow.
      return;
    }

    if (event.isFinalEvent()) {
      applyLast(state, event);
      state.setStatus(TraceStatus.COMPLETED);
      state.setCompleted(true);
      clearExpectation(state);
      return;
    }

    if (waiting && !event.getEventName().equals(state.getNextExpectedEvent())) {
      // On-time but not the awaited event: keep waiting.
      return;
    }

    applyLast(state, event);
    if (event.getNextExpectedEvent() != null) {
      state.setStatus(TraceStatus.WAITING_OTHER_EVENT);
      state.setNextExpectedEvent(event.getNextExpectedEvent());
      state.setNextExpectedBefore(deadlineOf(event));
    } else {
      state.setStatus(TraceStatus.STARTED);
      clearExpectation(state);
    }
  }

  /**
   * Returns the status to report for a query at {@code now}. A trace waiting past its deadline is
   * reported as {@link TraceStatus#TTL_EXPIRED_FOR_EVENT}; all other states are reported as stored.
   */
  public TraceStatus resolveEffectiveStatus(TraceState state, Instant now) {
    if (state.getStatus() == TraceStatus.WAITING_OTHER_EVENT
        && state.getNextExpectedBefore() != null
        && now.isAfter(state.getNextExpectedBefore())) {
      return TraceStatus.TTL_EXPIRED_FOR_EVENT;
    }
    return state.getStatus();
  }

  private Instant deadlineOf(EventRecord event) {
    return event.getNextEventTtlSeconds() == null
        ? null
        : event.getOccurredAt().plusSeconds(event.getNextEventTtlSeconds());
  }

  private void applyLast(TraceState state, EventRecord event) {
    state.setLastEventName(event.getEventName());
    state.setLastEventResult(event.getResult());
  }

  private void clearExpectation(TraceState state) {
    state.setNextExpectedEvent(null);
    state.setNextExpectedBefore(null);
  }
}
