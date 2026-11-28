"""Mock third-party metrics API (market + weather style data). Standard library only."""
from __future__ import annotations

import json
import math
import random
import time
from http.server import BaseHTTPRequestHandler, HTTPServer


def payload() -> list[dict]:
    t = time.time()
    return [
        {"name": "market_index", "description": "Simulated stock market index level", "unit": "pts",
         "value": round(4800 + 60 * math.sin(t / 120) + random.gauss(0, 5), 2), "tags": ["market", "finance"]},
        {"name": "social_sentiment", "description": "Social media sentiment score from -1 to 1", "unit": "score",
         "value": round(max(-1, min(1, 0.25 * math.sin(t / 200) + random.gauss(0, 0.05))), 3), "tags": ["social", "sentiment"]},
        {"name": "external_api_latency", "description": "Latency of a partner payment gateway", "unit": "ms",
         "value": round(max(20, random.gauss(180, 25)), 1), "tags": ["partner", "performance"]},
    ]


class Handler(BaseHTTPRequestHandler):
    def do_GET(self) -> None:  # noqa: N802
        if self.path == "/external/metrics":
            body = json.dumps(payload()).encode()
            self.send_response(200)
        else:
            body = b'{"error":"not found"}'
            self.send_response(404)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *args) -> None:  # keep container logs quiet
        pass


if __name__ == "__main__":
    print("external API listening on :9100")
    HTTPServer(("0.0.0.0", 9100), Handler).serve_forever()
