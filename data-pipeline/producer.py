"""Stage 1+2 - Collection and ingestion: publishes synthetic events to Kafka."""
from __future__ import annotations

import json
import logging
import time

from kafka import KafkaProducer

import config
from generators import make_iot_reading, make_transaction, make_user_event

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s producer %(message)s")
log = logging.getLogger(__name__)


def connect() -> KafkaProducer:
    while True:
        try:
            return KafkaProducer(
                bootstrap_servers=config.KAFKA_BOOTSTRAP,
                value_serializer=lambda v: json.dumps(v).encode("utf-8"),
                acks="all",
                linger_ms=50,
            )
        except Exception as exc:  # broker not ready yet
            log.warning("Kafka not ready (%s), retrying in 3s", exc)
            time.sleep(3)


def main() -> None:
    producer = connect()
    log.info("Connected to Kafka at %s", config.KAFKA_BOOTSTRAP)
    tick = 0
    while True:
        # roughly: 2 transactions/s, 10 user events/s, 5 IoT readings/s
        for _ in range(2):
            producer.send(config.TOPIC_TRANSACTIONS, make_transaction())
        for _ in range(10):
            producer.send(config.TOPIC_USER_EVENTS, make_user_event())
        for _ in range(5):
            producer.send(config.TOPIC_IOT, make_iot_reading())
        tick += 1
        if tick % 30 == 0:
            log.info("published %d batches", tick)
        time.sleep(1)


if __name__ == "__main__":
    main()
