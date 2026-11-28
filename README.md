# Advanced Real-time Analytics Platform

A real-time analytics dashboard for monitoring business metrics and user behaviour. Data from SQL, NoSQL, external
APIs and IoT sensors flows through a reactive Spring WebFlux backend and is streamed live to a React web dashboard and
a React Native mobile app. The platform adds full-text search (Elasticsearch), machine-learning predictions, anomaly
detection, serverless data processing and a rule-based alerting system.

> Internship Month 5 project - Advanced Full Stack Technologies

## Architecture

```mermaid
flowchart LR
    subgraph Sources
        S1[(PostgreSQL<br/>transactions)]
        S2[(MongoDB<br/>user events)]
        S3[External API]
        S4[IoT sensors]
        S5[Simulator]
    end
    P[Data pipeline<br/>Kafka producer + processor]
    B[analytics-backend<br/>Spring WebFlux]
    ES[(Elasticsearch)]
    ML[ml-models<br/>FastAPI]
    AL[alerting-service]
    FE[React dashboard]
    MO[React Native app]
    PR[Prometheus + Grafana]
    SL[serverless-functions<br/>AWS Lambda]

    S4 --> P --> S1
    P --> S2
    P -- aggregated IoT metrics --> B
    S1 --> B
    S2 --> B
    S3 --> B
    S5 --> B
    B -- index --> ES
    B -- history --> S2
    B <-- forecast --> ML
    B -- SSE metric stream --> AL
    AL -- raise alert --> B
    B -- SSE / WebSocket --> FE
    B -- WebSocket --> MO
    B -. /actuator/prometheus .-> PR
    SL -. batch aggregation .- B
```

## Requirements coverage

| Requirement | Implementation |
|---|---|
| Reactive programming with Spring WebFlux | `analytics-backend` - `Flux`/`Mono` end to end, R2DBC, reactive MongoDB and Elasticsearch, `WebClient` |
| Real-time streaming with WebSocket/SSE | SSE: `GET /api/analytics/metrics/stream`, `GET /api/alerts/stream` - WebSocket: `/ws/metrics` |
| Multiple data sources (SQL, NoSQL, APIs) | PostgreSQL (`SqlMetricSource`), MongoDB (`MongoMetricSource`), REST API (`ExternalApiMetricSource`), IoT via Kafka |
| Advanced search with Elasticsearch | `SearchService` + `search-service/` (synonyms, fuzzy search, autocomplete, filters, retention script) |
| Serverless functions for data processing | `serverless-functions/` - three AWS Lambda handlers + `serverless.yml` |
| Mobile app with React Native | `analytics-mobile/` (Expo) - live WebSocket data, push notifications, offline cache, biometric unlock |
| Data visualization with charts and graphs | `analytics-frontend/` (Recharts) and mobile (react-native-chart-kit) |
| Machine learning predictions | `ml-models/` - Holt + regression forecast, anomaly detection, clustering, pattern analysis |
| Alerting and notification system | `alerting-service/` - rules (threshold, hold time, cooldown) -> log, webhook, email, Expo push |

## Project structure

```
README.md
docker-compose.yml          Full local stack
analytics-backend/          Reactive Spring WebFlux application (Java 17, Maven)
analytics-frontend/         React dashboard (Vite, Recharts)
analytics-mobile/           React Native app (Expo)
data-pipeline/              Kafka producer, processor, mock external API (Python)
ml-models/                  ML service (FastAPI, scikit-learn)
search-service/             Elasticsearch index template, retention script, example queries
alerting-service/           Rule engine and notifications (Python)
serverless-functions/       AWS Lambda handlers + Serverless Framework config
infrastructure/             Kubernetes manifests and Terraform template
monitoring/                 Prometheus, alert rules, Grafana dashboard
performance/                k6 load test
docs/                       Architecture, API reference, deployment, testing
```

## Quick start

Requirements: Docker with Compose v2 (about 4 GB of free RAM).

```bash
cp .env.example .env          # change the secrets
docker compose up --build
```

| URL | What |
|---|---|
| http://localhost:3000 | Web dashboard (login: `analyst` / `analyst123`) |
| http://localhost:8080/actuator/health | Backend health |
| http://localhost:3001 | Grafana (admin / `GRAFANA_PASSWORD`) |
| http://localhost:9090 | Prometheus |

Within a few seconds the cards and chart start moving. Alerts appear when a rule in
`alerting-service/rules.yml` fires (the simulator injects an occasional spike on purpose).

### Demo users

| User | Role | Can |
|---|---|---|
| `admin` | ADMIN | everything |
| `analyst` | ANALYST | view data, search, run predictions |
| `viewer` | VIEWER | view data and search |
| `service` | SERVICE | machine account for the pipeline and alerting-service (ingest, raise alerts) |

Passwords are set in `.env` (defaults are in `.env.example`) - they are demo values and **must** be changed outside local use.

## Running services individually

```bash
# infrastructure only
docker compose up -d postgres mongo elasticsearch kafka

# backend (Java 17, Maven)
cd analytics-backend && mvn spring-boot:run

# ML service
cd ml-models && pip install -r requirements.txt && uvicorn app.main:app --port 8000

# data pipeline (three terminals)
cd data-pipeline && pip install -r requirements.txt
python external_api/server.py
python producer.py
python processor.py

# alerting service
cd alerting-service && pip install -r requirements.txt && python main.py

# web dashboard (proxies /api and /ws to localhost:8080)
cd analytics-frontend && npm install && npm run dev

# mobile app
cd analytics-mobile && npm install && EXPO_PUBLIC_API_URL=http://<your-LAN-IP>:8080 npx expo start
```

## API overview

All endpoints except `/api/auth/login` and the actuator health/prometheus endpoints require `Authorization: Bearer <JWT>`.
Streaming endpoints (SSE and WebSocket) also accept `?token=<JWT>` because browsers cannot set headers on them.
Full reference: [docs/api.md](docs/api.md).

| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/login` | Get a JWT |
| GET | `/api/analytics/metrics/stream` | SSE stream of live metrics (`?names=a,b` to filter) |
| GET | `/api/analytics/metrics/latest` | Latest value per metric |
| GET | `/api/analytics/metrics/history` | History of one metric (`name`, `minutes`) |
| GET | `/api/analytics/summary` | min / max / average over a window |
| GET | `/api/analytics/search` | Full-text, fuzzy search (`query`, `page`, `size`, `source`) |
| GET | `/api/analytics/search/suggest` | Autocomplete |
| POST | `/api/analytics/predict` | Forecast a metric (ANALYST, ADMIN) |
| POST | `/api/ingest/metrics` | Batch ingest (SERVICE, ADMIN) |
| GET / POST | `/api/alerts` | Recent alerts / raise an alert (SERVICE, ADMIN) |
| GET | `/api/alerts/stream` | SSE stream of alerts |
| WS | `/ws/metrics` | WebSocket metric stream |

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"analyst","password":"analyst123"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')

curl -N "localhost:8080/api/analytics/metrics/stream?token=$TOKEN"
curl -H "Authorization: Bearer $TOKEN" "localhost:8080/api/analytics/search?query=cpu"
curl -X POST -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"metricName":"requests_per_second","horizon":30}' localhost:8080/api/analytics/predict
```

## Security

* JWT authentication (HS256) with role-based authorization (ADMIN, ANALYST, VIEWER, SERVICE); BCrypt password hashing
* Per-IP rate limiting on `/api/**`, CORS restricted to configured origins, CSRF not applicable (stateless token API)
* Audit log of every API call (user, method, path, sanitised query) - tokens are masked
* Request validation (Bean Validation) and size limits on ingest and search
* Containers run as non-root users; secrets come from environment variables
* For production: terminate TLS at the ingress (TLS 1.2+), replace the in-memory user directory with an identity provider (OAuth2/OIDC) and move the rate limiter to Redis

## Testing

| Component | Command |
|---|---|
| Backend | `cd analytics-backend && mvn test` |
| ML service | `cd ml-models && pytest` |
| Data pipeline | `cd data-pipeline && pytest` |
| Alerting | `cd alerting-service && pytest` |
| Serverless | `cd serverless-functions && pytest` |
| Web dashboard | `cd analytics-frontend && npm test` |
| Mobile (logic) | `cd analytics-mobile && npm test` |
| Load test | `k6 run performance/load-test.js` (see [performance/](performance/README.md)) |

CI runs everything on every push (`.github/workflows/ci.yml`). More detail in [docs/testing.md](docs/testing.md).

## Further documentation

* [docs/architecture.md](docs/architecture.md) - design decisions, data flow, data pipeline stages
* [docs/api.md](docs/api.md) - request/response reference
* [docs/deployment.md](docs/deployment.md) - Docker, Kubernetes, AWS, serverless deployment
* [docs/testing.md](docs/testing.md) - test strategy and commands

## Author

Abdulrahim Ramjan Attar - [GitHub](https://github.com/abdulattar2005) - [LinkedIn](https://www.linkedin.com/in/abdulrahim-attar-884463257)
