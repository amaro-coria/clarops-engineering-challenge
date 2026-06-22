# Events can be looked up by a top-level metadata field via GET /events.
POST {{base_url}}/events
Content-Type: application/json
{
  "eventId": "evt-meta-{{run}}-1",
  "traceId": "trace-meta-{{run}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z",
  "metadata": { "country": "SE-{{run}}", "entityId": "company-1" }
}
HTTP 201

GET {{base_url}}/events?metadataKey=country&metadataValue=SE-{{run}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].traceId" == "trace-meta-{{run}}"
jsonpath "$[0].eventName" == "APPLICATION_RECEIVED"
jsonpath "$[0].metadata.country" == "SE-{{run}}"
