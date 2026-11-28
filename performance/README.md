# Performance testing

`load-test.js` is a [k6](https://k6.io) script with two scenarios running together:

| Scenario | Load | What it checks |
|---|---|---|
| `rest` | ramp 0 → 50 → 200 virtual users over 2 min | `/metrics/latest`, `/metrics/history`, `/search` |
| `websocket` | 100 concurrent connections for 2 min | `/ws/metrics` upgrade and that live metrics arrive |

Pass/fail thresholds: error rate < 1 %, p95 latency < 200 ms (latest), < 500 ms (history), < 800 ms (search).

```bash
docker compose up -d --build
k6 run -e BASE_URL=http://localhost:8080 performance/load-test.js
```

## Results

Record the output of your own run in `results/<date>.md` (machine, k6 summary, notes). No benchmark numbers are
included here on purpose: results depend on the machine, and this repository does not claim figures that were not measured.
