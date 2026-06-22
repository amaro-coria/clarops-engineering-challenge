# AI Usage

## Tools used

- Claude (Claude Code, Opus 4.8) for analysis, code generation, test generation and documentation.

## How AI was used

The challenge was first analyzed to surface the ambiguous requirements, then the open questions were
resolved into explicit decisions before any code was written. The work was broken into the small
tasks in `TASKS.md`, and each task was implemented and committed independently so the generated code
stayed reviewable.

## Prompts

### Prompt 1 - Requirement analysis

> Analyze this challenge. Identify the ambiguous requirements and the edge cases for a service that
> receives distributed events and tracks TTL expiration for the next expected event. For each open
> question, propose a reasonable default and the trade-off.

### Prompt 2 - Task breakdown

> Split the challenge into small, explicit implementation tasks suitable for an LLM-assisted
> workflow. Avoid broad tasks that require too much inference; each task should touch a narrow,
> well-defined part of the code.

### Prompt 3 - Unit test standard

> Define unit tests for the trace state-transition resolver.
>
> Use the following standard:
> - Test method names follow shouldExpectedBehavior_WhenCondition.
> - Each test validates one business rule only.
> - Use Arrange / Act / Assert structure.
> - Do not test Spring wiring; exercise the resolver directly with a fixed clock/time.
> - Cover state transitions, TTL expiration, final event behavior, duplicate events and late events.
> - Do not add tests for behavior not defined in the challenge unless clearly marked as an
> assumption.

### Prompt 4 - Hurl E2E scenarios

> Define Hurl end-to-end tests for the public HTTP contract.
>
> Cover: a trace that reaches STARTED, WAITING_OTHER_EVENT, COMPLETED and TTL_EXPIRED_FOR_EVENT,
> plus duplicate, unexpected and late events and an unknown trace. Validate only public API
> responses, not database internals. Make the suite repeatable by using unique ids per run, and make
> the TTL_EXPIRED case deterministic by using a past occurredAt with a tiny TTL.

## Accepted suggestions

- Lazy TTL evaluation in the status path instead of a scheduler.
- TTL calculated from `occurredAt` for determinism and testability.
- A projection table plus an append-only event table, rather than only current state.
- Storing `metadata` as `jsonb`.
- Idempotent duplicate handling via a unique `event_id` constraint.

## Rejected suggestions

- Kafka / message broker integration: out of scope for the MVP.
- Scheduler-based expiration: lazy evaluation is enough.
- RFC-7807 ProblemDetail and OpenAPI in the primary branch: deferred to keep the core simple (kept
  for a separate maximalist branch).

## Manual decisions and corrections

- **Jackson 3 vs Hibernate JSON mapping.** Spring Boot 4 ships Jackson 3 (`tools.jackson`), but
  Hibernate 7.2's bundled JSON `FormatMapper` targets Jackson 2, so `jsonb` writes failed at
  runtime. Added a custom `FormatMapper` backed by the Jackson 3 `ObjectMapper`, registered through
  a `HibernatePropertiesCustomizer`. This was found by reading the runtime stack trace, not from the
  initial generated code.
- **Foreign-key ordering.** The `event` row references `trace_state`, so the service saves and
  flushes the projection before inserting the event to satisfy the constraint on a brand-new trace.
- **Late vs unexpected events.** The resolver distinguishes an on-time wrong-name event (keep
  waiting) from an event arriving after the deadline (stays expired). This was made explicit rather
  than left to inference.
- **`finalEvent` precedence.** A final event completes the trace even if it also defines a next
  expected event.

## Validation

All unit tests and the full Hurl suite were executed locally and pass. `./mvnw verify` (tests plus
Spotless) succeeds.
