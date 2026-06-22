# Distributed Event Watchdog

A small Spring Boot service that ingests distributed events, tracks the state of a flow by
`traceId`, and reports whether the flow is `STARTED`, `WAITING_OTHER_EVENT`, `TTL_EXPIRED_FOR_EVENT`
or `COMPLETED`.

The original challenge brief is preserved in [CHALLENGE.md](CHALLENGE.md). Setup details for the
base project are in [SETUP.md](SETUP.md).

## Problem understanding

Services emit events that belong to a shared flow (`traceId`). An event can declare the next event
it expects and how long to wait for it (`nextEventTtlSeconds`). The watchdog must:

- create the trace on the first event;
- move it to `WAITING_OTHER_EVENT` while a next event is expected and its deadline has not passed;
- report `TTL_EXPIRED_FOR_EVENT` when the expected event does not arrive in time;
- move it to `COMPLETED` when an event is marked `finalEvent = true`.

Expiration is evaluated lazily when the status is read, so no scheduler or background job is needed.

## Endpoints

| Method |              Path              |              Description              |
|--------|--------------------------------|---------------------------------------|
| `POST` | `/api/events`                  | Ingest an event for a trace.          |
| `GET`  | `/api/traces/{traceId}/status` | Return the current status of a trace. |

> The application uses the context path `/api` (see `application.yaml`).

### POST /api/events

Request:

```json
{
  "eventId": "evt-001",
  "traceId": "trace-123",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z",
  "nextExpectedEvent": "RULES_EVALUATED",
  "nextEventTtlSeconds": 120,
  "finalEvent": false,
  "metadata": { "country": "MX", "entityId": "company-123" }
}
```

Response `201 Created`:

```json
{
  "traceId": "trace-123",
  "status": "WAITING_OTHER_EVENT",
  "lastEventName": "APPLICATION_RECEIVED",
  "lastEventResult": "SUCCESS",
  "nextExpectedEvent": "RULES_EVALUATED",
  "nextExpectedBefore": "2026-06-15T10:02:00Z",
  "eventsReceived": 1
}
```

### GET /api/traces/{traceId}/status

Response `200 OK` uses the same body as above. An unknown `traceId` returns `404`:

```json
{
  "timestamp": "2026-06-15T10:05:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "No trace found for traceId: trace-123"
}
```

Validation errors (missing required field, invalid `result`, negative TTL, malformed body) return
`400` with the same error shape.

## Status model

|         Status          |                                Meaning                                 |
|-------------------------|------------------------------------------------------------------------|
| `STARTED`               | An event was received that defines no next event and is not final.     |
| `WAITING_OTHER_EVENT`   | The latest event defined a next event and its deadline has not passed. |
| `TTL_EXPIRED_FOR_EVENT` | The expected event did not arrive before the deadline.                 |
| `COMPLETED`             | An event marked the flow as final (`finalEvent = true`).               |

### How TTL is calculated

The deadline is `occurredAt + nextEventTtlSeconds` (`nextExpectedBefore`). It is derived from the
event's own timestamp rather than the server clock, which keeps behavior deterministic and lets the
expiration path be tested without waiting in real time.

Expiration is computed on read: a trace stored as `WAITING_OTHER_EVENT` whose `nextExpectedBefore`
is in the past is reported as `TTL_EXPIRED_FOR_EVENT`.

## Data model

Two tables in schema `clarops_challenge_schema` (DDL in
`docker/init-scripts/db/01-init-schema.sql`):

- **`trace_state`** — one row per trace holding the current projection (status, last event, next
  expectation and deadline, `events_received`, `completed`). This answers the status query in a
  single primary-key lookup.
- **`event`** — append-only history of every received event. `event_id` is `UNIQUE` to enforce
  idempotency, `trace_id` is indexed and references `trace_state`, and `metadata` is stored as
  `jsonb`.

Storing both a projection and the history keeps reads cheap while retaining a full audit trail.

## Assumptions and decisions

These are the intentionally open questions and how they were resolved:

|                   Topic                   |                                                     Decision                                                     |
|-------------------------------------------|------------------------------------------------------------------------------------------------------------------|
| TTL basis                                 | Computed from `occurredAt`, not server receive time (deterministic and testable).                                |
| Duplicate `eventId`                       | Idempotent: the event is a no-op and the current state is returned. Enforced by a unique constraint.             |
| Unexpected `eventName` while waiting      | Recorded for audit and counted, but the trace keeps waiting for the originally expected event.                   |
| Expected event arrives after the deadline | Recorded but does not resurrect the flow; the status stays `TTL_EXPIRED_FOR_EVENT`.                              |
| Events after `COMPLETED`                  | Recorded and counted, but the terminal status does not change. A completed trace is never reported expired.      |
| `result = ERROR`                          | Treated as the event outcome, not the trace outcome: an `ERROR` event can still define a next event or be final. |
| First event is final                      | Trace goes straight to `COMPLETED`. `finalEvent` wins over `nextExpectedEvent` if both are present.              |
| `metadata`                                | Stored as `jsonb`.                                                                                               |
| Consistency                               | Each event is applied in a single `@Transactional` method; the projection is the single source of truth.         |
| Unknown `traceId`                         | `404 Not Found`.                                                                                                 |

## Trade-offs

- **Lazy expiration** avoids a scheduler but means the expired status only materializes when the
  trace is read. That is sufficient for this MVP.
- **`occurredAt`-based TTL** trusts the producer's clock. A real system might prefer receive time or
  a hybrid; the resolver isolates this rule so it is easy to change.
- **Expiration and completion are terminal.** Late or post-completion events are kept for audit but
  never change a terminal status, which keeps the state machine simple and predictable.
- **`events_received` counts accepted events.** Unexpected and late events are counted (they were
  received and stored), but a re-delivered `eventId` is a no-op and does not increment the counter.

## How to run

Prerequisites: Java 21, Docker, and the `docker/.env` file (see [SETUP.md](SETUP.md)):

```bash
cp docker/example.env docker/.env
./mvnw spring-boot:run
```

Spring Boot starts the PostgreSQL container automatically and runs the init script. Verify:

```bash
curl http://localhost:8080/api/health   # -> clarops sr engineer challenge
```

Run the unit tests:

```bash
./mvnw test
```

## How to run the Hurl tests

With the application running:

```bash
hurl --test \
  --variable base_url=http://localhost:8080/api \
  --variable run=$(uuidgen) \
  --variable now=$(date -u +%Y-%m-%dT%H:%M:%SZ) \
  hurl/*.hurl
```

The `run` variable gives each execution unique trace and event ids so the suite is repeatable
against a persistent database; `now` provides a current timestamp for the WAITING scenarios.

The suite covers the four required statuses plus duplicate, unexpected, late and unknown-trace
cases:

```
hurl/
  started-flow.hurl
  waiting-other-event-flow.hurl
  completed-flow.hurl
  ttl-expired-flow.hurl
  duplicate-event.hurl
  unexpected-event.hurl
  late-event.hurl
  unknown-trace.hurl
```

## Project structure

```
com.clara.challenge
  config/      Clock bean, Jackson 3 JSON format mapper for Hibernate jsonb
  events/
    EventController          POST /events, GET /traces/{traceId}/status
    EventService             transactional ingest and status query
    TraceStatusResolver      pure state machine (transitions + lazy TTL)
    TraceState, EventRecord  JPA entities (projection + history)
    *Repository              Spring Data repositories
    GlobalExceptionHandler   400 / 404 responses
    dto/                     request, response, MapStruct mapper
```

`TraceStatusResolver` holds the business rules and has no persistence or clock state, so it is unit
tested directly. `EventService` is tested with mocked repositories for idempotency and not-found.

## Tests

- `TraceStatusResolverTest` — state transitions, TTL expiration, final event, unexpected and late
  events.
- `EventServiceTest` — duplicate `eventId` idempotency and unknown-trace behavior.
- Hurl — end-to-end validation through the public HTTP contract.

## Maximalist additions (this branch)

This branch layers a few production-leaning extras on top of the MVP:

- **RFC-7807 error responses.** `GlobalExceptionHandler` extends `ResponseEntityExceptionHandler`
  and returns `application/problem+json` for 404 (unknown trace) and 400 (validation, with the
  failing fields under an `errors` property).
- **Metadata search.** `GET /api/events?metadataKey=country&metadataValue=MX` returns events whose
  top-level `metadata` field matches, using a `jsonb` query (`metadata ->> :key = :value`).
- **OpenAPI / Swagger UI.** Provided by springdoc; available at `/api/swagger-ui/index.html` and
  `/api/v3/api-docs`.
- **Observability.** Actuator exposes `health` (with component details), `info`, `metrics`,
  `mappings`, `beans` and `env` under `/api/actuator`.

