"""AWS Lambda functions for serverless data processing (Python 3.12).

* aggregate_metrics - API Gateway endpoint: aggregates a batch of metrics (avg/min/max/p95 per name)
* process_stream_event - SQS/Kinesis-style event handler: validates and normalises metric records
* daily_report - scheduled (EventBridge) function: builds a daily summary and stores it in S3
All business logic lives in pure functions so it can be unit tested without AWS.
"""
from __future__ import annotations

import json
import math
import os
from collections import defaultdict
from datetime import datetime, timezone


def _percentile(sorted_values: list[float], pct: float) -> float:
    if not sorted_values:
        return 0.0
    k = max(0, min(len(sorted_values) - 1, math.ceil(pct / 100 * len(sorted_values)) - 1))
    return sorted_values[k]


def aggregate(metrics: list[dict]) -> dict[str, dict]:
    groups: dict[str, list[float]] = defaultdict(list)
    for m in metrics:
        try:
            name, value = str(m["name"]), float(m["value"])
        except (KeyError, TypeError, ValueError):
            continue
        groups[name].append(value)
    out = {}
    for name, values in groups.items():
        values.sort()
        out[name] = {
            "count": len(values),
            "min": round(values[0], 2),
            "max": round(values[-1], 2),
            "avg": round(sum(values) / len(values), 2),
            "p95": round(_percentile(values, 95), 2),
        }
    return out


def normalise_record(raw: dict) -> dict | None:
    """Validate one incoming record; returns the cleaned record or None to drop it."""
    try:
        value = float(raw["value"])
        if math.isnan(value) or math.isinf(value):
            return None
        return {
            "name": str(raw["name"]).strip().lower().replace(" ", "_"),
            "value": value,
            "unit": raw.get("unit", ""),
            "timestamp": raw.get("timestamp") or datetime.now(timezone.utc).isoformat(),
        }
    except (KeyError, TypeError, ValueError):
        return None


def _response(status: int, body: dict) -> dict:
    return {"statusCode": status, "headers": {"Content-Type": "application/json"}, "body": json.dumps(body)}


def aggregate_metrics(event, context=None):
    try:
        payload = json.loads(event.get("body") or "{}")
        metrics = payload["metrics"]
        if not isinstance(metrics, list) or len(metrics) > 10000:
            raise ValueError("metrics must be a list with at most 10000 items")
    except (KeyError, ValueError, json.JSONDecodeError) as exc:
        return _response(400, {"error": f"invalid request: {exc}"})
    return _response(200, {"aggregates": aggregate(metrics)})


def process_stream_event(event, context=None):
    records = []
    for rec in event.get("Records", []):
        try:
            raw = json.loads(rec.get("body") or rec["kinesis"]["data"])
        except (KeyError, json.JSONDecodeError, TypeError):
            continue
        cleaned = normalise_record(raw)
        if cleaned:
            records.append(cleaned)
    return {"processed": len(records), "dropped": len(event.get("Records", [])) - len(records), "records": records}


def daily_report(event, context=None):
    """Summarise metrics supplied by the event (or a configured source) and upload to S3 when configured."""
    metrics = event.get("metrics", [])
    report = {"date": datetime.now(timezone.utc).date().isoformat(), "aggregates": aggregate(metrics)}
    bucket = os.getenv("REPORT_BUCKET")
    if bucket:
        import boto3  # available in the Lambda runtime
        boto3.client("s3").put_object(
            Bucket=bucket, Key=f"reports/{report['date']}.json",
            Body=json.dumps(report).encode(), ContentType="application/json")
    return report
