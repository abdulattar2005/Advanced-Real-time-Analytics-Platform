# Search capabilities and example queries

All queries below can be run in Kibana Dev Tools. The backend exposes the first three through
`GET /api/analytics/search` and `GET /api/analytics/search/suggest`.

| Capability | Example |
|---|---|
| Full-text search across all metrics | `GET metrics/_search { "query": { "multi_match": { "query": "cpu", "fields": ["name^3","description","tags"] } } }` |
| Fuzzy search (typos) | `{ "multi_match": { "query": "reponse tiem", "fields": ["name","description"], "fuzziness": "AUTO" } }` |
| Synonym matching | Searching `ram` also finds `memory_usage` (synonym filter in the index template) |
| Autocomplete | `{ "match_phrase_prefix": { "name": "resp" } }` |
| Faceted search (filter by source) | `{ "bool": { "must": { "match": { "name": "users" } }, "filter": { "term": { "source": "SIMULATED" } } } }` |
| Time-based filtering | `{ "range": { "timestamp": { "gte": "now-15m" } } }` |
| Aggregations | `{ "size": 0, "aggs": { "by_name": { "terms": { "field": "name.raw" }, "aggs": { "avg": { "avg": { "field": "value" } } } } } }` |
| Geo-spatial (IoT) | `{ "geo_distance": { "distance": "50km", "location": { "lat": 18.52, "lon": 73.85 } } }` — requires documents that carry a `location` |
