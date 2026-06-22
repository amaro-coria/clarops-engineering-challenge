# A trace waiting on an event whose deadline is already in the past is TTL_EXPIRED_FOR_EVENT.
# occurredAt is fixed in the past with a 1s TTL, so the deadline is always expired on read.
POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-expired-{{run}}-1",
  "traceId": "trace-expired-{{run}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2020-01-01T00:00:00Z",
  "nextExpectedEvent": "RULES_EVALUATED",
  "nextEventTtlSeconds": 1
}
HTTP 201
[Asserts]
jsonpath "$.status" == "TTL_EXPIRED_FOR_EVENT"

GET {{base_url}}/traces/trace-expired-{{run}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "TTL_EXPIRED_FOR_EVENT"
jsonpath "$.nextExpectedEvent" == "RULES_EVALUATED"
jsonpath "$.eventsReceived" == 1
