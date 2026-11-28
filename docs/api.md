# API reference

Base URL: `http://localhost:8080`. JSON everywhere except the two SSE endpoints.
Errors use Spring's default JSON (`timestamp`, `status`, `error`, `message`, `path`).

## Authentication

### `POST /api/auth/login`
```json
{ "username": "analyst", "password": "analyst123" }
```
`200`
```json
{ "token": "eyJ...", "tokenType": "Bearer", "expiresInSeconds": 7200, "roles": ["ANALYST"] }
```
`401` for wrong credentials. Send the token as `Authorization: Bearer <token>`.
Streaming endpoints (`.../stream`, `/ws/**`) also accept `?token=<token>`.

## Metrics

`Metric` object:
```json
{ "id": "uuid", "name": "cpu_usage", "description": "CPU utilisation of application servers",
  "source": "SIMULATED", "value": 52.4, "unit": "%", "tags": ["system"], "timestamp": "2026-11-28T10:15:30Z" }
```
`source` is one of `SIMULATED, SQL, NOSQL, EXTERNAL_API, IOT, PIPELINE`.

| Endpoint | Roles | Description |
|---|---|---|
| `GET /api/analytics/metrics/stream?names=a,b` | any | SSE. Event name `metric`, data = `Metric`. A comment line is sent every 15 s as keep-alive |
| `GET /api/analytics/metrics/latest` | any | Array of the newest `Metric` per name |
| `GET /api/analytics/metrics/history?name=cpu_usage&minutes=15` | any | `Metric[]`, oldest first. `minutes` 1-1440 |
| `GET /api/analytics/summary?name=cpu_usage&minutes=15` | any | `{ name, windowMinutes, count, min, max, average }` |

## Search

### `GET /api/analytics/search?query=cpu&page=0&size=20&source=SIMULATED`
Full-text + fuzzy (`fuzziness=AUTO`), name boosted x3, newest first. Empty `query` lists everything.
```json
{ "query": "cpu", "page": 0, "totalHits": 1234, "results": [ /* Metric */ ] }
```
If Elasticsearch is unavailable the response is an empty result (never a 5xx).

### `GET /api/analytics/search/suggest?prefix=resp`
`["response_time_ms"]` - up to 10 distinct metric names (autocomplete).

## Predictions

### `POST /api/analytics/predict` (ANALYST, ADMIN)
```json
{ "metricName": "requests_per_second", "horizon": 30 }
```
`horizon` 1-120 (default 30). `200`:
```json
{ "metricName": "requests_per_second", "model": "holt+linear-ensemble(w_holt=0.62)",
  "forecast": [ { "timestamp": "2026-11-28T10:16:00Z", "value": 431.2 } ], "note": null }
```
`404` if there are fewer than 5 points of history. When the ML service is down `model` is `local-linear-regression` and `note` explains it.

## Ingest (SERVICE, ADMIN)

### `POST /api/ingest/metrics`
```json
{ "metrics": [ { "name": "iot_temperature_avg", "description": "...", "unit": "C", "value": 41.2,
                 "tags": ["iot"], "source": "IOT" } ] }
```
1-1000 items. `200` `{ "accepted": 1 }`.

## Alerts

| Endpoint | Roles | Description |
|---|---|---|
| `GET /api/alerts` | any | Last 50 alerts, newest first |
| `POST /api/alerts` | SERVICE, ADMIN | Raise an alert: `{ ruleId, metricName, severity, message, value, threshold }` |
| `GET /api/alerts/stream` | any | SSE, event name `alert` |

## WebSocket

`ws://localhost:8080/ws/metrics?token=<jwt>&names=cpu_usage,error_rate` - each text frame is one `Metric` JSON object.
`names` is optional.

## Operational

| Endpoint | Description |
|---|---|
| `GET /actuator/health` (+ `/liveness`, `/readiness`) | Health, public |
| `GET /actuator/prometheus` | Micrometer metrics, public (restrict at the network level in production) |

## ML service (internal, port 8000)

| Endpoint | Body | Result |
|---|---|---|
| `POST /predict/trend` | `{ metric, points:[{timestamp,value}], horizon }` | `{ metric, model, forecast:[{timestamp,value}], lower, upper }` |
| `POST /anomaly/detect` | `{ metric, values }` | `{ count, anomalies:[{index,value,robust_z}] }` |
| `POST /cluster` | `{ series:{name:[...]}, k }` | `{ clusters:{name:label} }` |
| `POST /patterns` | `{ metric, values }` | trend, volatility, seasonality |
| `GET /health` | | `{ status: "UP" }` |
Interactive docs: `http://localhost:8000/docs` (FastAPI) when the service is run directly.
