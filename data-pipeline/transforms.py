"""Validation and aggregation logic of the processing stage (pure functions, unit tested)."""
from __future__ import annotations

from datetime import datetime, timezone
from statistics import mean


def _parse_ts(value: str) -> datetime:
    ts = datetime.fromisoformat(value)
    return ts if ts.tzinfo else ts.replace(tzinfo=timezone.utc)


def validate_transaction(raw: dict) -> dict | None:
    """Return a clean transaction or None if the record must be dropped."""
    try:
        amount = float(raw["amount"])
        if amount <= 0 or amount > 1_000_000:
            return None
        if raw.get("status") not in ("COMPLETED", "FAILED", "REFUNDED"):
            return None
        return {
            "customer_id": str(raw["customer_id"])[:64],
            "amount": round(amount, 2),
            "category": str(raw["category"])[:64],
            "status": raw["status"],
            "created_at": _parse_ts(raw["created_at"]).replace(tzinfo=None),  # TIMESTAMP column is naive UTC
        }
    except (KeyError, ValueError, TypeError):
        return None


def validate_user_event(raw: dict) -> dict | None:
    try:
        return {
            "event_id": str(raw["event_id"]),
            "session_id": str(raw["session_id"]),
            "type": str(raw["type"]),
            "page": str(raw.get("page", "")),
            "timestamp": _parse_ts(raw["timestamp"]),
        }
    except (KeyError, ValueError, TypeError):
        return None


def aggregate_iot(readings: list[dict]) -> list[dict]:
    """Collapse a window of IoT readings into dashboard metrics (ingest API format)."""
    valid = [r for r in readings if isinstance(r.get("temperature"), (int, float))
             and isinstance(r.get("vibration"), (int, float))]
    if not valid:
        return []
    return [
        {"name": "iot_temperature_avg", "description": "Average temperature across IoT sensors",
         "unit": "°C", "value": round(mean(r["temperature"] for r in valid), 2),
         "tags": ["iot", "sensors"], "source": "IOT"},
        {"name": "iot_vibration_max", "description": "Highest vibration level across IoT sensors",
         "unit": "mm/s", "value": round(max(r["vibration"] for r in valid), 3),
         "tags": ["iot", "sensors"], "source": "IOT"},
        {"name": "iot_active_devices", "description": "Distinct IoT devices reporting in the window",
         "unit": "devices", "value": float(len({r.get("device_id") for r in valid})),
         "tags": ["iot", "sensors"], "source": "IOT"},
    ]
