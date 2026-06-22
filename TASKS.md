# Tasks

The work was split into small, explicit tasks so that each step had a narrow scope and the
AI-assisted edits stayed bounded. Each task maps to one or two commits.

## Task 1 - Define data model and DDL

- Add `trace_state` (current projection) and `event` (append-only history) tables.
- Add the `event_id` unique constraint, the `trace_id` index and the `metadata` jsonb column.
- Append the DDL to `docker/init-scripts/db/01-init-schema.sql`.

## Task 2 - Domain enums, entities and repositories

- Add `TraceStatus` and `EventResult` enums.
- Map `TraceState` and `EventRecord` JPA entities to the schema.
- Add `TraceStateRepository` and `EventRepository` (with `findByEventId`).

## Task 3 - Request/response contracts

- Add `IngestEventRequest` with Bean Validation on the required fields.
- Add `TraceStatusResponse`.
- Add a MapStruct `EventMapper` for request-to-entity and state-to-response mapping.

## Task 4 - Trace state machine

- Implement `TraceStatusResolver.applyEvent` for first event, waiting, advance, unexpected, late,
  final and post-terminal cases.
- Implement `resolveEffectiveStatus` for lazy TTL evaluation on read.
- Keep the resolver free of persistence and clock state so it is unit testable.

## Task 5 - Event ingestion service

- Implement `EventService.ingest`: idempotent duplicate handling, create-or-load projection,
  persist the event, apply the transition, save inside one transaction.
- Implement `getStatus` with unknown-trace handling.
- Add a `Clock` bean for deterministic time.

## Task 6 - Controller

- Add `EventController` with `POST /events` (201) and `GET /traces/{traceId}/status`.

## Task 7 - Error handling

- Add `GlobalExceptionHandler` for 400 (validation, unreadable body) and 404 (unknown trace).

## Task 8 - Unit tests

- Test the state machine and the service idempotency using the standard in `AI_USAGE.md`.

## Task 9 - Hurl end-to-end tests

- Add the four required status scenarios plus duplicate, unexpected, late and unknown-trace.
- Make the suite repeatable with per-run unique ids.

## Task 10 - Documentation

- Update `README.md` with problem understanding, decisions, trade-offs and run instructions.
- Add `TASKS.md` and `AI_USAGE.md`.

