# A trace whose event defines a next event with a future deadline is WAITING_OTHER_EVENT.
POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-waiting-{{run}}-1",
  "traceId": "trace-waiting-{{run}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "{{now}}",
  "nextExpectedEvent": "RULES_EVALUATED",
  "nextEventTtlSeconds": 3600
}
HTTP 201
[Asserts]
jsonpath "$.status" == "WAITING_OTHER_EVENT"
jsonpath "$.nextExpectedEvent" == "RULES_EVALUATED"
jsonpath "$.nextExpectedBefore" != null

GET {{base_url}}/traces/trace-waiting-{{run}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "WAITING_OTHER_EVENT"
jsonpath "$.nextExpectedEvent" == "RULES_EVALUATED"
jsonpath "$.eventsReceived" == 1
