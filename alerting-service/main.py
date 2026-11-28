"""Alerting service: consumes the backend SSE metric stream, evaluates rules, raises alerts."""
from __future__ import annotations

import json
import logging
import os
import time

import requests

from engine import Engine, load_rules
from notifiers import notify

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s alerting %(message)s")
log = logging.getLogger(__name__)

BACKEND = os.getenv("BACKEND_URL", "http://localhost:8080")
USER = os.getenv("SERVICE_USER", "service")
PASSWORD = os.getenv("SERVICE_PASSWORD", "service123")
RULES_FILE = os.getenv("RULES_FILE", "rules.yml")


def login() -> str:
    r = requests.post(f"{BACKEND}/api/auth/login", json={"username": USER, "password": PASSWORD}, timeout=5)
    r.raise_for_status()
    return r.json()["token"]


def sse_events(token: str):
    """Yield parsed JSON payloads of 'metric' events (minimal SSE parser)."""
    with requests.get(f"{BACKEND}/api/analytics/metrics/stream", stream=True, timeout=(5, 60),
                      headers={"Authorization": f"Bearer {token}", "Accept": "text/event-stream"}) as resp:
        resp.raise_for_status()
        data_lines: list[str] = []
        for raw in resp.iter_lines(decode_unicode=True):
            if raw is None:
                continue
            if raw.startswith("data:"):
                data_lines.append(raw[5:].strip())
            elif raw == "" and data_lines:
                try:
                    yield json.loads("".join(data_lines))
                except json.JSONDecodeError:
                    pass
                data_lines = []


def raise_alert(token: str, alert: dict) -> None:
    r = requests.post(f"{BACKEND}/api/alerts", json=alert, timeout=5,
                      headers={"Authorization": f"Bearer {token}"})
    r.raise_for_status()


def main() -> None:
    engine = Engine(load_rules(RULES_FILE))
    log.info("loaded %d rules", len(engine.rules))
    while True:
        try:
            token = login()
            log.info("connected to %s", BACKEND)
            for metric in sse_events(token):
                for alert in engine.evaluate(metric["name"], float(metric["value"])):
                    notify(alert)
                    try:
                        raise_alert(token, alert)
                    except requests.RequestException as exc:
                        log.error("could not store alert: %s", exc)
        except requests.RequestException as exc:
            log.warning("backend unavailable (%s); retrying in 5s", exc)
            time.sleep(5)


if __name__ == "__main__":
    main()
