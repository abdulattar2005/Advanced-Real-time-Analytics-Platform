# Monitoring

* **Prometheus** scrapes `analytics-backend:8080/actuator/prometheus` (Micrometer) every 15 s.
* **Alert rules** (`alert-rules.yml`): backend down, p95 latency > 500 ms, JVM heap > 90%.
* **Grafana** (http://localhost:3001, admin / `GRAFANA_PASSWORD`) is provisioned with the Prometheus data source and the
  "Analytics Backend" dashboard (requests/s, p95 latency, JVM heap, uptime).

Business metrics (CPU, revenue, users ...) are shown in the React/React Native apps; Grafana covers the health of the platform itself.
