# A flow advances to WAITING and then COMPLETED when a final event arrives.
POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-completed-{{run}}-1",
  "traceId": "trace-completed-{{run}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "{{now}}",
  "nextExpectedEvent": "DECISION_MADE",
  "nextEventTtlSeconds": 3600
}
HTTP 201
[Asserts]
jsonpath "$.status" == "WAITING_OTHER_EVENT"

POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-completed-{{run}}-2",
  "traceId": "trace-completed-{{run}}",
  "eventName": "DECISION_MADE",
  "result": "SUCCESS",
  "occurredAt": "{{now}}",
  "finalEvent": true
}
HTTP 201
[Asserts]
jsonpath "$.status" == "COMPLETED"

GET {{base_url}}/traces/trace-completed-{{run}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "COMPLETED"
jsonpath "$.lastEventName" == "DECISION_MADE"
jsonpath "$.eventsReceived" == 2
