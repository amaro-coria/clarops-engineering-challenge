package com.clara.challenge.events;

/** Raised when a status query targets a traceId that has no recorded events. */
public class TraceNotFoundException extends RuntimeException {

  public TraceNotFoundException(String traceId) {
    super("No trace found for traceId: " + traceId);
  }
}
