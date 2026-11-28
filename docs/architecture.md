# Architecture

## 1. Goals

* Show business and system metrics **live** (sub-second latency from source to screen)
* Combine **heterogeneous sources**: SQL, NoSQL, REST APIs, IoT streams
* Stay responsive under many concurrent viewers -> non-blocking, reactive end to end
* Make historical data **searchable** and **predictable**, and notify people when something is wrong

## 2. Components

| Component | Tech | Responsibility |
|---|---|---|
| `analytics-backend` | Java 17, Spring Boot 3.2, WebFlux, R2DBC, reactive MongoDB, Spring Data Elasticsearch | Merges sources into one stream, serves REST/SSE/WebSocket, persistence, search, security |
| `analytics-frontend` | React 18, Vite, Recharts | Live dashboard, search, forecasts, alerts |
| `analytics-mobile` | React Native (Expo) | Live metrics over WebSocket, push notifications, offline cache, biometric unlock |
| `data-pipeline` | Python, Kafka, psycopg2, pymongo | Ingests synthetic business, user and IoT events and stores them |
| `ml-models` | FastAPI, NumPy, scikit-learn | Forecasting, anomaly detection, clustering, pattern analysis |
| `search-service` | Elasticsearch 8 | Index template (synonyms), retention script, query catalogue |
| `alerting-service` | Python | Evaluates rules on the live stream and notifies |
| `serverless-functions` | AWS Lambda (Python) | Batch aggregation, record normalisation, scheduled daily report |
| `monitoring` | Prometheus, Grafana | Health and performance of the platform |

## 3. Data flow

1. **Collection** - `producer.py` simulates three feeds (transactions ~2/s, user events ~10/s, IoT readings ~5/s). The backend adds its own simulator, a REST data source and database queries.
2. **Ingestion** - the feeds are published to Kafka topics `business.transactions`, `user.events`, `iot.sensors`.
3. **Processing** - `processor.py` validates each record (invalid ones are dropped and counted), then
   * inserts transactions into **PostgreSQL**,
   * inserts user events into **MongoDB**,
   * aggregates IoT readings in 5-second windows and pushes the result to `POST /api/ingest/metrics`.
4. **Collection into one stream** - `MetricStreamService` merges all `MetricSource` implementations (simulation, SQL every 5 s, MongoDB every 5 s, external API every 10 s, ingest API) into one hot `Flux` using `Sinks.many().multicast()`.
5. **Delivery** - every subscriber (SSE client, WebSocket client, alerting-service) receives each metric; slow consumers never block producers (`directBestEffort`).
6. **Storage** - in parallel, metrics are buffered (`bufferTimeout`, 100 items or 5 s) and written to MongoDB (`metric_history`, 7-day TTL index) and indexed in Elasticsearch.
7. **Analysis** - `POST /api/analytics/predict` loads the last 30 minutes of history and calls the ML service; if it is unreachable a local least-squares forecast is used.
8. **Alerting** - `alerting-service` consumes the SSE stream, evaluates rules and posts alerts back to the backend, which stores and broadcasts them.
9. **Visualization** - React and React Native render the stream; Grafana shows platform health.

## 4. Key design decisions

| Decision | Reason |
|---|---|
| WebFlux instead of Spring MVC | Thousands of long-lived SSE/WebSocket connections need non-blocking I/O instead of one thread per connection |
| One merged hot stream (`Sinks`) | Sources are produced once and fanned out to any number of subscribers; adding a source means implementing `MetricSource` |
| SSE for the web, WebSocket for mobile | SSE is simple and auto-reconnects in browsers; React Native has no `EventSource`, WebSocket works everywhere |
| `?token=` on streaming endpoints | `EventSource` and browser WebSocket cannot set an `Authorization` header; tokens are masked in the audit log |
| Batched persistence | One database write per metric (~8/s) would waste I/O; batching keeps load constant |
| Graceful degradation | If Elasticsearch, MongoDB, SQL, the external API or the ML service is down, the live stream keeps working (each source/sink has its own error handling) |
| ML as a separate Python service | Python has the ML ecosystem; the backend only depends on a small JSON contract and has a fallback |
| Token kept in memory in the web app | Reduces exposure to XSS token theft compared with `localStorage` |

## 5. Machine-learning features

| Feature | Method | Endpoint |
|---|---|---|
| Trend prediction | Holt's double exponential smoothing blended with linear regression (weights = inverse in-sample error), prediction interval from residuals | `POST /predict/trend` |
| Anomaly detection | Robust z-score (median/MAD) **and** Isolation Forest must agree | `POST /anomaly/detect` |
| Clustering | K-Means on profiles (mean, std, volatility, slope) to group similar metrics | `POST /cluster` |
| Pattern recognition | Trend direction, volatility class, dominant seasonality via autocorrelation | `POST /patterns` |

Not implemented (listed in the assignment sample as ideas): recommendation engine, sentiment analysis of text, classification models.
`social_sentiment` is a simulated metric from the mock external API, not the result of NLP.

## 6. Scalability notes

* The backend is stateless except for the in-memory stream and rate limiter; run several replicas behind a load balancer. For multi-replica fan-out replace the in-process sink with Kafka/Redis Streams and the rate limiter with Redis.
* Elasticsearch data older than 7 days is removed by `search-service/retention.sh` (use data streams + ILM at scale); MongoDB history has a 7-day TTL.
* Kubernetes manifests include an HPA (CPU 70 %).
