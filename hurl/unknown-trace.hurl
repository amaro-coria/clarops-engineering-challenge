# Querying a traceId that has no recorded events returns 404.
GET {{base_url}}/traces/trace-does-not-exist-{{run}}/status
HTTP 404
[Asserts]
jsonpath "$.status" == 404
jsonpath "$.error" == "Not Found"
