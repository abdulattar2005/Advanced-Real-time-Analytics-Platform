"""Stage 3+4 - Processing and storage: consumes Kafka, validates, stores and forwards metrics."""
from __future__ import annotations

import json
import logging
import time

import psycopg2
import requests
from kafka import KafkaConsumer
from pymongo import MongoClient

import config
from transforms import aggregate_iot, validate_transaction, validate_user_event

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s processor %(message)s")
log = logging.getLogger(__name__)

INSERT_TX = ("INSERT INTO transactions (customer_id, amount, category, status, created_at) "
             "VALUES (%(customer_id)s, %(amount)s, %(category)s, %(status)s, %(created_at)s)")


class BackendClient:
    """Pushes aggregated metrics to the backend ingest API using a service-account JWT."""

    def __init__(self) -> None:
        self.token: str | None = None
        self.token_expiry = 0.0

    def _login(self) -> None:
        r = requests.post(f"{config.BACKEND_URL}/api/auth/login",
                          json={"username": config.SERVICE_USER, "password": config.SERVICE_PASSWORD}, timeout=5)
        r.raise_for_status()
        body = r.json()
        self.token = body["token"]
        self.token_expiry = time.time() + body["expiresInSeconds"] - 60

    def push(self, metrics: list[dict]) -> None:
        if not metrics:
            return
        try:
            if not self.token or time.time() > self.token_expiry:
                self._login()
            r = requests.post(f"{config.BACKEND_URL}/api/ingest/metrics", json={"metrics": metrics},
                              headers={"Authorization": f"Bearer {self.token}"}, timeout=5)
            r.raise_for_status()
        except requests.RequestException as exc:
            log.warning("could not push metrics to backend: %s", exc)
            self.token = None


def connect_consumer() -> KafkaConsumer:
    while True:
        try:
            return KafkaConsumer(
                config.TOPIC_TRANSACTIONS, config.TOPIC_USER_EVENTS, config.TOPIC_IOT,
                bootstrap_servers=config.KAFKA_BOOTSTRAP,
                group_id="analytics-processor",
                value_deserializer=lambda b: json.loads(b.decode("utf-8")),
                auto_offset_reset="latest",
                enable_auto_commit=True,
            )
        except Exception as exc:
            log.warning("Kafka not ready (%s), retrying in 3s", exc)
            time.sleep(3)


def connect_postgres():
    while True:
        try:
            conn = psycopg2.connect(config.POSTGRES_DSN)
            conn.autocommit = True
            return conn
        except psycopg2.OperationalError as exc:
            log.warning("PostgreSQL not ready (%s), retrying in 3s", exc)
            time.sleep(3)


def main() -> None:
    consumer = connect_consumer()
    pg = connect_postgres()
    mongo = MongoClient(config.MONGODB_URI)[config.MONGODB_DB]
    backend = BackendClient()
    iot_window: list[dict] = []
    window_start = time.time()
    dropped = 0
    log.info("processor running")

    while True:
        batches = consumer.poll(timeout_ms=1000)
        for tp, records in batches.items():
            for record in records:
                raw = record.value
                if tp.topic == config.TOPIC_TRANSACTIONS:
                    tx = validate_transaction(raw)
                    if tx is None:
                        dropped += 1
                        continue
                    with pg.cursor() as cur:
                        cur.execute(INSERT_TX, tx)
                elif tp.topic == config.TOPIC_USER_EVENTS:
                    event = validate_user_event(raw)
                    if event is None:
                        dropped += 1
                        continue
                    mongo.user_events.insert_one(event)
                elif tp.topic == config.TOPIC_IOT:
                    iot_window.append(raw)

        if time.time() - window_start >= config.IOT_WINDOW_SECONDS:
            backend.push(aggregate_iot(iot_window))
            iot_window.clear()
            window_start = time.time()
            if dropped:
                log.info("dropped %d invalid records so far", dropped)


if __name__ == "__main__":
    main()
