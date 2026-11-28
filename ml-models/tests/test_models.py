import math
from datetime import datetime, timedelta, timezone

import numpy as np
from fastapi.testclient import TestClient

from app import anomaly, clustering, forecasting, patterns
from app.main import app

client = TestClient(app)


def test_forecast_follows_linear_trend():
    y = [100 + 5 * i for i in range(40)]
    f = forecasting.forecast(y, 5)
    assert len(f.values) == 5
    # next true value is 300; forecast should be close
    assert abs(f.values[0] - 300) < 5
    assert all(lo <= v <= hi for lo, v, hi in zip(f.lower, f.values, f.upper))


def test_forecast_rejects_short_series():
    try:
        forecasting.forecast([1, 2, 3], 3)
        assert False, "expected ValueError"
    except ValueError:
        pass


def test_anomaly_detects_injected_spike():
    rng = np.random.default_rng(1)
    y = list(50 + rng.normal(0, 1, 200))
    y[120] = 150
    found = anomaly.detect(y)
    assert 120 in [a["index"] for a in found]
    assert len(found) <= 6  # few false positives


def test_clustering_separates_flat_and_growing_series():
    series = {
        "flat_a": [10, 10.1, 9.9, 10, 10.2, 9.8],
        "flat_b": [11, 10.9, 11.1, 11, 10.8, 11.2],
        "grow_a": [10, 20, 30, 40, 50, 60],
        "grow_b": [12, 22, 33, 41, 52, 61],
    }
    labels = clustering.cluster(series, k=2)
    assert labels["flat_a"] == labels["flat_b"]
    assert labels["grow_a"] == labels["grow_b"]
    assert labels["flat_a"] != labels["grow_a"]


def test_pattern_detects_seasonality():
    y = [50 + 10 * math.sin(2 * math.pi * i / 12) for i in range(96)]
    result = patterns.analyse(y)
    assert result["seasonality_period"] in (12, 24, 36)
    assert result["trend"] == "stable"


def test_predict_endpoint_contract_matches_backend():
    start = datetime(2026, 1, 1, tzinfo=timezone.utc)
    points = [{"timestamp": (start + timedelta(seconds=i)).isoformat(), "value": 10 + i} for i in range(30)]
    r = client.post("/predict/trend", json={"metric": "m", "points": points, "horizon": 4})
    assert r.status_code == 200
    body = r.json()
    assert body["metric"] == "m" and len(body["forecast"]) == 4
    assert set(body["forecast"][0]) == {"timestamp", "value"}


def test_predict_endpoint_validates_input():
    r = client.post("/predict/trend", json={"metric": "m", "points": [], "horizon": 4})
    assert r.status_code == 422
