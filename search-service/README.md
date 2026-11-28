# search-service

Elasticsearch configuration for the platform: index template (synonym analyzer, mappings), a retention script and a
list of supported queries. The Spring WebFlux backend writes to and queries the `metrics` index.

```bash
docker compose up -d elasticsearch
ES_URL=http://localhost:9200 ./setup.sh      # install the template BEFORE the backend creates the index
ES_URL=http://localhost:9200 ./retention.sh   # delete data older than 7 days (schedule daily)
```
In `docker-compose.yml` the one-shot `search-setup` service installs the template and the backend waits for it.
For large production volumes use data streams with ILM rollover instead of a single index.
