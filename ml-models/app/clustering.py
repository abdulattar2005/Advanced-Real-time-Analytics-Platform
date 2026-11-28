"""Segment metrics into behaviour groups with K-Means on simple statistical profiles."""
from __future__ import annotations

import numpy as np
from sklearn.cluster import KMeans
from sklearn.preprocessing import StandardScaler


def profile(values: list[float]) -> list[float]:
    y = np.asarray(values, dtype=float)
    mean = float(np.mean(y))
    std = float(np.std(y))
    cv = std / mean if mean else 0.0  # coefficient of variation = volatility
    slope = float(np.polyfit(np.arange(len(y)), y, 1)[0]) if len(y) > 1 else 0.0
    return [mean, std, cv, slope]


def cluster(series: dict[str, list[float]], k: int = 3) -> dict[str, int]:
    names = [n for n, v in series.items() if len(v) >= 3]
    if len(names) < 2:
        raise ValueError("at least 2 series with 3+ points are required")
    k = min(k, len(names))
    features = StandardScaler().fit_transform(np.array([profile(series[n]) for n in names]))
    labels = KMeans(n_clusters=k, n_init=10, random_state=42).fit_predict(features)
    return {n: int(l) for n, l in zip(names, labels)}
