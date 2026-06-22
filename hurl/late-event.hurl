# The awaited event arriving after the deadline does not resurrect the flow: it stays expired.
POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-late-{{run}}-1",
  "traceId": "trace-late-{{run}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2020-01-01T00:00:00Z",
  "nextExpectedEvent": "RULES_EVALUATED",
  "nextEventTtlSeconds": 1
}
HTTP 201
[Asserts]
jsonpath "$.status" == "TTL_EXPIRED_FOR_EVENT"

POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-late-{{run}}-2",
  "traceId": "trace-late-{{run}}",
  "eventName": "RULES_EVALUATED",
  "result": "SUCCESS",
  "occurredAt": "2020-01-01T01:00:00Z"
}
HTTP 201
[Asserts]
jsonpath "$.status" == "TTL_EXPIRED_FOR_EVENT"

GET {{base_url}}/traces/trace-late-{{run}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "TTL_EXPIRED_FOR_EVENT"
jsonpath "$.eventsReceived" == 2
