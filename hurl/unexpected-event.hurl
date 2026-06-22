# An on-time event that is not the awaited one is recorded but does not advance the trace.
POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-unexpected-{{run}}-1",
  "traceId": "trace-unexpected-{{run}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "{{now}}",
  "nextExpectedEvent": "RULES_EVALUATED",
  "nextEventTtlSeconds": 3600
}
HTTP 201
[Asserts]
jsonpath "$.status" == "WAITING_OTHER_EVENT"

POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-unexpected-{{run}}-2",
  "traceId": "trace-unexpected-{{run}}",
  "eventName": "SOMETHING_ELSE",
  "result": "SUCCESS",
  "occurredAt": "{{now}}"
}
HTTP 201
[Asserts]
jsonpath "$.status" == "WAITING_OTHER_EVENT"
jsonpath "$.nextExpectedEvent" == "RULES_EVALUATED"

GET {{base_url}}/traces/trace-unexpected-{{run}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "WAITING_OTHER_EVENT"
jsonpath "$.lastEventName" == "APPLICATION_RECEIVED"
jsonpath "$.eventsReceived" == 2
