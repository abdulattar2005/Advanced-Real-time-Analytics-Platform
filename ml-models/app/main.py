"""ML service for the analytics platform (FastAPI)."""
from __future__ import annotations

from datetime import datetime, timedelta, timezone

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from . import anomaly, clustering, forecasting, patterns

app = FastAPI(title="Analytics ML Service", version="1.0.0")


class Point(BaseModel):
    timestamp: datetime
    value: float


class TrendRequest(BaseModel):
    metric: str
    points: list[Point] = Field(min_length=5, max_length=20000)
    horizon: int = Field(default=30, ge=1, le=120)


class SeriesRequest(BaseModel):
    metric: str = ""
    values: list[float] = Field(min_length=3, max_length=20000)


class ClusterRequest(BaseModel):
    series: dict[str, list[float]]
    k: int = Field(default=3, ge=2, le=10)


def _parse(ts: datetime) -> datetime:
    return ts if ts.tzinfo else ts.replace(tzinfo=timezone.utc)


@app.get("/health")
def health() -> dict:
    return {"status": "UP"}


@app.post("/predict/trend")
def predict_trend(req: TrendRequest) -> dict:
    pts = sorted(req.points, key=lambda p: p.timestamp)
    try:
        result = forecasting.forecast([p.value for p in pts], req.horizon)
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc

    last = _parse(pts[-1].timestamp)
    step = (last - _parse(pts[0].timestamp)) / max(1, len(pts) - 1)
    step = max(step, timedelta(seconds=1))
    stamps = [(last + step * (i + 1)).isoformat() for i in range(req.horizon)]
    return {
        "metric": req.metric,
        "model": result.model,
        "forecast": [{"timestamp": t, "value": v} for t, v in zip(stamps, result.values)],
        "lower": result.lower,
        "upper": result.upper,
    }


@app.post("/anomaly/detect")
def detect_anomalies(req: SeriesRequest) -> dict:
    try:
        found = anomaly.detect(req.values)
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    return {"metric": req.metric, "count": len(found), "anomalies": found}


@app.post("/cluster")
def cluster_metrics(req: ClusterRequest) -> dict:
    try:
        return {"clusters": clustering.cluster(req.series, req.k)}
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc


@app.post("/patterns")
def find_patterns(req: SeriesRequest) -> dict:
    try:
        return {"metric": req.metric, **patterns.analyse(req.values)}
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
