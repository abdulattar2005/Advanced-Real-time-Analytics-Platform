# Advanced Real-time Analytics Platform

**Project Documentation** - Backend Development Internship, Month 5

Author: Abdulrahim Ramjan Attar | GitHub: github.com/abdulattar2005

## 1. Introduction

This project is a real-time analytics dashboard for monitoring business metrics and user behaviour. It collects data from SQL databases, NoSQL databases, external APIs and IoT sensors, processes it with a reactive Spring WebFlux backend and streams it live to a React web dashboard and a React Native mobile app. It adds full-text search with Elasticsearch, machine-learning predictions, serverless data processing and a rule-based alerting system.

The project covers the Month 5 task requirements: reactive programming, real-time streaming, multiple data sources, advanced search, serverless functions, a mobile app, data visualization, machine learning and alerting.

## 2. Objectives

- Show metrics with sub-second latency from source to screen.
- Combine heterogeneous data sources (SQL, NoSQL, REST API, IoT) into one stream.
- Remain responsive with many concurrent viewers by using non-blocking I/O end to end.
- Make data searchable, forecast trends and detect anomalies.
- Notify people automatically when a metric crosses a threshold.
- Provide a secure, containerised and monitored system that can be deployed with one command.

## 3. Requirements Coverage

| Requirement | Implementation |
|---|---|
| Reactive programming with Spring WebFlux | analytics-backend uses Flux and Mono end to end, with R2DBC, reactive MongoDB, reactive Elasticsearch and WebClient |
| Real-time streaming with WebSocket/SSE | SSE endpoints for metrics and alerts; WebSocket endpoint /ws/metrics |
| Multiple data sources | PostgreSQL, MongoDB, external REST API, IoT feed through Kafka |
| Advanced search with Elasticsearch | Full-text, fuzzy, synonym, autocomplete and filtered search |
| Serverless functions | Three AWS Lambda handlers with Serverless Framework configuration |
| Mobile app with React Native | Expo app with live data, push notifications, offline cache and biometric unlock |
| Data visualization | Recharts on the web, react-native-chart-kit on mobile, Grafana for platform health |
| Machine learning predictions | Forecasting, anomaly detection, clustering and pattern analysis service |
| Alerting and notifications | Rule engine with log, webhook, email and Expo push channels |

## 4. System Architecture

The platform is made of independent services that communicate through HTTP, Server-Sent Events, WebSocket and Kafka. A diagram is in the root README.md.

| Component | Technology | Responsibility |
|---|---|---|
| analytics-backend | Java 17, Spring Boot 3.2, WebFlux | Merges sources into one stream; REST, SSE and WebSocket API; persistence; search; security |
| analytics-frontend | React 18, Vite, Recharts | Live dashboard, search, forecasts, alerts |
| analytics-mobile | React Native, Expo | Mobile dashboard |
| data-pipeline | Python, Kafka, psycopg2, pymongo | Ingestion, validation and storage of events |
| ml-models | FastAPI, NumPy, scikit-learn | Machine-learning endpoints |
| search-service | Elasticsearch 8 | Index template, synonyms, retention script |
| alerting-service | Python | Evaluates rules on the live stream and notifies |
| serverless-functions | AWS Lambda, Python | Batch aggregation, normalisation, daily report |
| monitoring | Prometheus, Grafana | Health and performance of the platform |

### 4.1 Data flow

1. **Collection:** the producer simulates transactions (about 2 per second), user events (about 10 per second) and IoT readings (about 5 per second). The backend also has its own simulator, a REST data source and database queries.
2. **Ingestion:** events are published to the Kafka topics business.transactions, user.events and iot.sensors.
3. **Processing:** the processor validates each record, drops invalid ones, inserts transactions into PostgreSQL, user events into MongoDB and sends 5-second IoT aggregates to the backend ingest API.
4. **Merging:** the MetricStreamService merges every MetricSource into one hot stream using a Reactor multicast sink.
5. **Delivery:** each subscriber (browser, mobile app, alerting service) receives every metric. Slow consumers never block producers.
6. **Storage:** metrics are buffered (100 items or 5 seconds) and written to MongoDB history (7-day TTL) and indexed in Elasticsearch.
7. **Analysis:** the predict endpoint loads recent history and calls the ML service, with a local fallback model.
8. **Alerting:** the alerting service consumes the stream, evaluates rules and posts alerts back, which are stored and broadcast.
9. **Visualization:** React, React Native and Grafana display the results.

### 4.2 Key design decisions

| Decision | Reason |
|---|---|
| WebFlux instead of Spring MVC | Many long-lived SSE and WebSocket connections need non-blocking I/O |
| One merged hot stream | Each source is produced once and fanned out to any number of subscribers; adding a source means implementing one interface |
| SSE for web, WebSocket for mobile | Browsers reconnect SSE automatically; React Native has no EventSource |
| Token in query string on streaming endpoints only | EventSource and browser WebSocket cannot send an Authorization header; tokens are masked in the audit log |
| Batched persistence | One write per metric would waste I/O; batches keep database load constant |
| Graceful degradation | If Elasticsearch, MongoDB, SQL, the external API or the ML service is down, the live stream keeps working |
| ML as a separate Python service | Python has the ML ecosystem; the backend depends only on a small JSON contract and has a fallback |

## 5. Module Description

### 5.1 analytics-backend (Spring WebFlux)

| Package | Contents |
|---|---|
| config | SecurityConfig (JWT, CORS, role rules), WebSocketConfig, SqlInitConfig, Elasticsearch index initializer |
| controller | AuthController, AnalyticsController, IngestController, AlertController |
| service | MetricStreamService, SearchService, PredictionService, AlertService and four MetricSource implementations (simulation, SQL, MongoDB, external API) |
| security | JwtService, JwtAuthFilter, RateLimitFilter, AuditLogFilter, UserDirectory |
| repository | MongoDB and Elasticsearch documents and reactive repositories |
| websocket | MetricsWebSocketHandler |

Each data source implements the MetricSource interface and is merged into one stream. The SQL source counts revenue and orders of the last minute; the MongoDB source counts user events and purchases; the external API source uses a non-blocking WebClient with timeout and retry with back-off; the prediction service calls the ML service and falls back to a local least-squares forecast.

### 5.2 analytics-frontend (React)

The dashboard has a login page, metric cards with sparklines, a live chart with optional forecast overlay, an alerts panel and a search panel with autocomplete and source filter. The EventSource stream is buffered and flushed twice per second to avoid needless re-renders. The JWT is kept in memory only. The prediction button is shown only to the ANALYST and ADMIN roles.

### 5.3 analytics-mobile (React Native)

| Feature | Implementation |
|---|---|
| Real-time display | WebSocket with automatic reconnect (back-off 1 s to 30 s) |
| Charts | react-native-chart-kit line chart |
| Push notifications | expo-notifications: local notification for new alerts, Expo push token for server-sent push |
| Offline caching | AsyncStorage snapshot of the last metrics, shown with a timestamp when offline |
| Biometric authentication | expo-local-authentication unlocks the session stored in SecureStore |

### 5.4 data-pipeline

Producer, processor and a mock external API. Transactions are validated (positive amount, allowed status, parsable timestamp) before being stored; invalid records are counted and dropped. IoT readings are aggregated into average temperature, maximum vibration and number of active devices.

### 5.5 ml-models (FastAPI)

| Feature | Method |
|---|---|
| Trend prediction | Holt double exponential smoothing blended with linear regression (weights from in-sample error) with prediction interval |
| Anomaly detection | Robust z-score (median and MAD) combined with Isolation Forest; both must agree |
| Clustering | K-Means on profiles of mean, standard deviation, volatility and slope |
| Pattern recognition | Trend direction, volatility class and dominant seasonality by autocorrelation |

Recommendation engine, text sentiment analysis and supervised classification are not implemented. The social_sentiment metric is simulated by the mock external API.

### 5.6 search-service (Elasticsearch)

The index template defines a synonym analyzer (for example cpu and processor, memory and ram) and the field mappings. Supported queries: full-text, fuzzy (typo tolerant), synonym, autocomplete, filtering by source, time-range filtering and aggregations. A retention script removes data older than 7 days.

### 5.7 alerting-service

Rules are defined in rules.yml with metric, operator (gt or lt), threshold, hold time, cooldown and severity. The hold time avoids alerts on a single spike; the cooldown avoids alert floods. Fired alerts go to the log, an optional Slack-compatible webhook, optional email and optional Expo push, and are stored by the backend.

### 5.8 serverless-functions

| Function | Trigger | Purpose |
|---|---|---|
| aggregate_metrics | HTTP API POST /aggregate | Count, min, max, average and p95 per metric name |
| process_stream_event | SQS | Validate and normalise incoming metric records |
| daily_report | Scheduled, once per day | Build a daily summary and store it in S3 |

## 6. Data Model

| Store | Object | Main fields |
|---|---|---|
| PostgreSQL | transactions | id, customer_id, amount, category, status, created_at (index on created_at) |
| MongoDB | user_events | event_id, session_id, type, page, timestamp |
| MongoDB | metric_history | id, name, source, value, unit, tags, timestamp (7-day TTL index) |
| MongoDB | alerts | id, ruleId, metricName, severity, message, value, threshold, timestamp |
| Elasticsearch | metrics | name, description (synonym analyzer), source, value, unit, tags, timestamp |

## 7. API Summary

| Method | Path | Roles | Description |
|---|---|---|---|
| POST | /api/auth/login | public | Returns a JWT |
| GET | /api/analytics/metrics/stream | any | SSE stream of live metrics |
| GET | /api/analytics/metrics/latest | any | Latest value per metric |
| GET | /api/analytics/metrics/history | any | History of one metric |
| GET | /api/analytics/summary | any | Min, max and average over a window |
| GET | /api/analytics/search | any | Full-text and fuzzy search |
| GET | /api/analytics/search/suggest | any | Autocomplete |
| POST | /api/analytics/predict | ANALYST, ADMIN | Forecast a metric |
| POST | /api/ingest/metrics | SERVICE, ADMIN | Batch ingest |
| GET, POST | /api/alerts | any / SERVICE, ADMIN | List and raise alerts |
| GET | /api/alerts/stream | any | SSE stream of alerts |
| WS | /ws/metrics | any | WebSocket metric stream |

The complete reference with request and response examples is in [api.md](api.md).

## 8. Security

- JWT (HS256) authentication and role-based authorization with four roles: ADMIN, ANALYST, VIEWER and SERVICE.
- BCrypt password hashing; BCrypt runs on a separate scheduler so it never blocks the event loop.
- Per-IP rate limiting on /api, CORS limited to configured origins, stateless sessions.
- Audit log of every API call with user, method, path and sanitised query string.
- Bean Validation and size limits on request bodies and query parameters.
- Containers run as non-root; secrets are supplied through environment variables.
- For production: TLS 1.2 or higher at the ingress, an OAuth2 or OIDC identity provider in place of the demo user list, and a Redis-based rate limiter when several replicas run.

## 9. Deployment

| Option | How |
|---|---|
| Local or single host | `docker compose up --build` starts the whole stack with health-check ordering |
| Kubernetes | Templates for Deployment, Service, HPA (CPU 70 percent), Secret and Ingress with SSE-aware settings |
| AWS | Terraform template for ECR repositories, an encrypted private S3 bucket and a CloudWatch log group |
| Serverless | `serverless deploy` in the serverless-functions folder |

After `docker compose up`, the dashboard is at http://localhost:3000, the backend at port 8080, Grafana at port 3001 and Prometheus at port 9090. Details: [deployment.md](deployment.md).

## 10. Monitoring and Performance

Prometheus scrapes the backend through Micrometer. Alert rules cover backend down, p95 HTTP latency above 500 ms and JVM heap above 90 percent. Grafana is provisioned with a dashboard for requests per second, p95 latency, heap usage and uptime. A k6 load test (REST ramp up to 200 virtual users plus 100 WebSocket connections) with latency thresholds is in the performance folder. Benchmark figures should be recorded from your own run; none are claimed here.

## 11. Testing

| Component | Framework | Test cases included |
|---|---|---|
| analytics-backend | JUnit 5, Reactor StepVerifier, Mockito | JWT issue, verify and wrong-key rejection; stream fan-out and name filter; latest-value map; local forecast maths |
| ml-models | pytest | Forecast accuracy on a linear trend; anomaly spike detection; clustering separation; seasonality detection; endpoint contract and validation (7 tests) |
| data-pipeline | pytest | Transaction and event validation; IoT aggregation; external API contract (5 tests) |
| alerting-service | pytest | Hold time, recovery, cooldown, operators, rules file (7 tests) |
| serverless-functions | pytest | Aggregation statistics, HTTP status codes, record normalisation (4 tests) |
| analytics-frontend | Vitest | Rolling window and value formatting (3 tests) |
| analytics-mobile | node test runner | Rolling window and reconnect back-off (2 tests) |

A GitHub Actions workflow runs all suites on every push. A manual end-to-end checklist is in [testing.md](testing.md).

## 12. Limitations and Future Work

- Data is simulated; connecting real business systems means implementing MetricSource or posting to the ingest API.
- User accounts are an in-memory demo list; production needs an identity provider.
- The stream and rate limiter live in one process; several replicas need Kafka or Redis Streams for fan-out and Redis for rate limits.
- Elasticsearch retention uses a script; data streams with ILM suit larger volumes.
- Not implemented: recommendation engine, text sentiment analysis, supervised classification.
- Kubernetes and Terraform files are reference templates and were not applied to a live cluster.

## 13. Conclusion

The platform delivers a complete real-time analytics pipeline: data from several kinds of source is merged by a reactive backend, streamed to web and mobile clients, stored, searched, forecast and monitored, and raises alerts when metrics cross thresholds. The design keeps each concern in its own service, degrades gracefully when a dependency is unavailable, and can be started locally with a single command.
