# Testing

## Automated tests

| Component | Framework | Covers |
|---|---|---|
| `analytics-backend` | JUnit 5, Reactor `StepVerifier`, Mockito | JWT issue/verify/reject wrong key, stream fan-out and name filter, latest-value map, local forecast maths |
| `ml-models` | pytest, FastAPI `TestClient` | forecast accuracy on a linear trend, interval ordering, anomaly spike detection with few false positives, clustering separation, seasonality detection, endpoint contract and validation |
| `data-pipeline` | pytest | validation of good/bad transactions and events, IoT aggregation, external API contract |
| `alerting-service` | pytest | hold time, recovery reset, cooldown, `gt`/`lt` operators, bundled rules load |
| `serverless-functions` | pytest | aggregation statistics (min/max/avg/p95), HTTP handler status codes, record normalisation |
| `analytics-frontend` | Vitest | rolling window logic, value formatting |
| `analytics-mobile` | `node --test` | rolling window logic, reconnect back-off |

Run everything via the commands in the README, or push to GitHub to run `.github/workflows/ci.yml`.

## Manual end-to-end checklist

1. `docker compose up --build`; wait until `docker compose ps` shows all services running.
2. Open http://localhost:3000, log in as `viewer` - cards update, the prediction button is not offered.
3. Log in as `analyst` - click a card, press **Predict next 30 steps** - a dashed forecast line appears.
4. Search `cpu`, then a typo such as `reponse` - results are found; pick a source filter.
5. Wait for an alert (spikes occur about once per 100 samples per metric) - it appears in the Alerts panel and in the backend log (`AUDIT`, `ALERT`).
6. `docker compose stop ml-service` and predict again - the note says the local fallback model was used.
7. `docker compose stop elasticsearch` - the live chart keeps running; search returns an empty list.
8. Open the mobile app (Expo Go), sign in, enable biometrics on the device, restart the app - it asks for biometrics.
9. Turn on airplane mode in the app - status switches to offline and the last data is shown from cache.
10. Grafana http://localhost:3001 -> "Analytics Backend" dashboard shows traffic.

## Load testing

See [../performance/README.md](../performance/README.md) (k6, REST + WebSocket scenarios with latency thresholds).
