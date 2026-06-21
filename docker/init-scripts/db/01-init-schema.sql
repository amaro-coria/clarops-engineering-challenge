-- ============================================================
-- Clarops Challenge — Initial Schema
-- Distributed event tracking, TTL expiration, and operational
-- flow analysis.
-- Idempotent — safe to re-execute.
-- UUIDs must be provided by the application layer.
-- ============================================================
CREATE
  SCHEMA IF NOT EXISTS clarops_challenge_schema;
SET
search_path TO clarops_challenge_schema;

-- -------------------------
-- health
-- Single-row table used by the health endpoint.
-- -------------------------
CREATE
  TABLE
    IF NOT EXISTS health(
      id BIGSERIAL PRIMARY KEY,
      message VARCHAR(255) NOT NULL
    );

INSERT
  INTO
    health(message) SELECT
      'clarops sr engineer challenge'
    WHERE
      NOT EXISTS(
        SELECT
          1
        FROM
          health
      );

-- -------------------------
-- trace_state
-- Current projected state of a distributed flow, keyed by trace_id.
-- One row per trace; updated as events arrive.
-- -------------------------
CREATE
  TABLE
    IF NOT EXISTS trace_state(
      trace_id VARCHAR(255) PRIMARY KEY,
      status VARCHAR(32) NOT NULL,
      last_event_name VARCHAR(255) NOT NULL,
      last_event_result VARCHAR(16) NOT NULL,
      next_expected_event VARCHAR(255),
      next_expected_before TIMESTAMPTZ,
      events_received INTEGER NOT NULL DEFAULT 0,
      completed BOOLEAN NOT NULL DEFAULT FALSE,
      created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
      updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
    );

-- -------------------------
-- event
-- Append-only history of every received event.
-- event_id is unique to support idempotent ingestion.
-- -------------------------
CREATE
  TABLE
    IF NOT EXISTS event(
      id UUID PRIMARY KEY,
      event_id VARCHAR(255) NOT NULL UNIQUE,
      trace_id VARCHAR(255) NOT NULL REFERENCES trace_state(trace_id),
      event_name VARCHAR(255) NOT NULL,
      result VARCHAR(16) NOT NULL,
      occurred_at TIMESTAMPTZ NOT NULL,
      next_expected_event VARCHAR(255),
      next_event_ttl_seconds INTEGER,
      final_event BOOLEAN NOT NULL DEFAULT FALSE,
      metadata JSONB,
      received_at TIMESTAMPTZ NOT NULL DEFAULT now()
    );

CREATE
  INDEX IF NOT EXISTS idx_event_trace_id ON
  event(trace_id);
