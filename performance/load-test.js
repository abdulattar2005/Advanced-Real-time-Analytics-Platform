// k6 load test:  k6 run -e BASE_URL=http://localhost:8080 performance/load-test.js
import http from "k6/http";
import ws from "k6/ws";
import { check, sleep } from "k6";

const BASE = __ENV.BASE_URL || "http://localhost:8080";

export const options = {
  scenarios: {
    rest: {
      executor: "ramping-vus",
      stages: [
        { duration: "30s", target: 50 },
        { duration: "1m", target: 200 },
        { duration: "30s", target: 0 },
      ],
      exec: "rest",
    },
    websocket: { executor: "constant-vus", vus: 100, duration: "2m", exec: "socket" },
  },
  thresholds: {
    http_req_failed: ["rate<0.01"],
    "http_req_duration{endpoint:latest}": ["p(95)<200"],
    "http_req_duration{endpoint:history}": ["p(95)<500"],
    "http_req_duration{endpoint:search}": ["p(95)<800"],
  },
};

export function setup() {
  const res = http.post(`${BASE}/api/auth/login`, JSON.stringify({ username: "analyst", password: "analyst123" }),
    { headers: { "Content-Type": "application/json" } });
  check(res, { "login ok": (r) => r.status === 200 });
  return { token: res.json("token") };
}

export function rest(data) {
  const params = (endpoint) => ({ headers: { Authorization: `Bearer ${data.token}` }, tags: { endpoint } });
  check(http.get(`${BASE}/api/analytics/metrics/latest`, params("latest")), { "latest 200": (r) => r.status === 200 });
  check(http.get(`${BASE}/api/analytics/metrics/history?name=cpu_usage&minutes=15`, params("history")), { "history 200": (r) => r.status === 200 });
  check(http.get(`${BASE}/api/analytics/search?query=cpu`, params("search")), { "search 200": (r) => r.status === 200 });
  sleep(1);
}

export function socket(data) {
  const url = `${BASE.replace("http", "ws")}/ws/metrics?token=${data.token}`;
  const res = ws.connect(url, {}, (s) => {
    let received = 0;
    s.on("message", () => { received++; });
    s.setTimeout(() => { check(received, { "received live metrics": (n) => n > 0 }); s.close(); }, 20000);
  });
  check(res, { "ws upgraded": (r) => r && r.status === 101 });
}
