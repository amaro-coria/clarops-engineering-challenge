# Querying a traceId that has no recorded events returns an RFC-7807 404 problem.
GET {{base_url}}/traces/trace-does-not-exist-{{run}}/status
HTTP 404
[Asserts]
jsonpath "$.status" == 404
jsonpath "$.title" == "Trace not found"
jsonpath "$.detail" contains "trace-does-not-exist-{{run}}"
