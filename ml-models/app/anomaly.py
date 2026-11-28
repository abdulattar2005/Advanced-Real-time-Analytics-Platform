"""Anomaly detection: robust z-score (median/MAD) combined with an Isolation Forest."""
from __future__ import annotations

import numpy as np
from sklearn.ensemble import IsolationForest


def detect(values: list[float], z_threshold: float = 3.5, contamination: float = 0.02) -> list[dict]:
    y = np.asarray(values, dtype=float)
    if len(y) < 10:
        raise ValueError("at least 10 observations are required")

    median = np.median(y)
    mad = np.median(np.abs(y - median)) or 1e-9
    robust_z = 0.6745 * (y - median) / mad

    forest = IsolationForest(contamination=contamination, random_state=42, n_estimators=100)
    labels = forest.fit_predict(y.reshape(-1, 1))  # -1 = outlier

    anomalies = []
    for i, (z, label) in enumerate(zip(robust_z, labels)):
        stat_flag = abs(z) > z_threshold
        forest_flag = label == -1
        if stat_flag and forest_flag:  # require both detectors to agree -> fewer false alarms
            anomalies.append({"index": i, "value": float(y[i]), "robust_z": round(float(z), 2)})
    return anomalies
