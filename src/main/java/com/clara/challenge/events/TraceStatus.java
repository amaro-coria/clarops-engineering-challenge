package com.clara.challenge.events;

/** Lifecycle states a distributed flow can be reported as. */
public enum TraceStatus {
  STARTED,
  WAITING_OTHER_EVENT,
  TTL_EXPIRED_FOR_EVENT,
  COMPLETED
}
