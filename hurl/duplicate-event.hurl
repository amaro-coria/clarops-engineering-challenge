# A re-delivered eventId is idempotent: the trace is unchanged and the event is not counted twice.
POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-dup-{{run}}-1",
  "traceId": "trace-dup-{{run}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z"
}
HTTP 201
[Asserts]
jsonpath "$.status" == "STARTED"
jsonpath "$.eventsReceived" == 1

POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-dup-{{run}}-1",
  "traceId": "trace-dup-{{run}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z"
}
HTTP 201
[Asserts]
jsonpath "$.status" == "STARTED"
jsonpath "$.eventsReceived" == 1

GET {{base_url}}/traces/trace-dup-{{run}}/status
HTTP 200
[Asserts]
jsonpath "$.eventsReceived" == 1
