# A trace whose first event defines no next event and is not final stays STARTED.
POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-started-{{run}}-1",
  "traceId": "trace-started-{{run}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z",
  "metadata": { "country": "MX" }
}
HTTP 201
[Asserts]
jsonpath "$.traceId" == "trace-started-{{run}}"
jsonpath "$.status" == "STARTED"
jsonpath "$.eventsReceived" == 1

GET {{base_url}}/traces/trace-started-{{run}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "STARTED"
jsonpath "$.lastEventName" == "APPLICATION_RECEIVED"
jsonpath "$.lastEventResult" == "SUCCESS"
jsonpath "$.nextExpectedEvent" == null
