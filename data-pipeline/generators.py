"""Synthetic event generators used by the producer (stand-ins for real business, user and IoT feeds)."""
from __future__ import annotations

import random
import uuid
from datetime import datetime, timezone

CATEGORIES = ["electronics", "fashion", "grocery", "books", "home", "sports"]
EVENT_TYPES = ["page_view", "click", "add_to_cart", "purchase", "search"]
EVENT_WEIGHTS = [50, 25, 12, 5, 8]
DEVICES = [f"sensor-{i:02d}" for i in range(1, 9)]


def now_iso() -> str:
    return datetime.now(timezone.utc).isoformat()


def make_transaction() -> dict:
    return {
        "customer_id": f"cust-{random.randint(1, 500):04d}",
        "amount": round(random.lognormvariate(3.6, 0.7), 2),
        "category": random.choice(CATEGORIES),
        "status": random.choices(["COMPLETED", "FAILED"], weights=[95, 5])[0],
        "created_at": now_iso(),
    }


def make_user_event() -> dict:
    return {
        "event_id": str(uuid.uuid4()),
        "session_id": f"sess-{random.randint(1, 800):04d}",
        "type": random.choices(EVENT_TYPES, weights=EVENT_WEIGHTS)[0],
        "page": random.choice(["/", "/products", "/cart", "/checkout", "/search"]),
        "timestamp": now_iso(),
    }


def make_iot_reading() -> dict:
    return {
        "device_id": random.choice(DEVICES),
        "temperature": round(random.gauss(41, 3), 2),
        "vibration": round(abs(random.gauss(0.8, 0.25)), 3),
        "timestamp": now_iso(),
    }
