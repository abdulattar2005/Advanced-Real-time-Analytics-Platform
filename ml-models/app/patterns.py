"""Pattern recognition: trend direction, volatility and dominant seasonality (autocorrelation)."""
from __future__ import annotations

import numpy as np


def analyse(values: list[float]) -> dict:
    y = np.asarray(values, dtype=float)
    if len(y) < 8:
        raise ValueError("at least 8 observations are required")

    slope = float(np.polyfit(np.arange(len(y)), y, 1)[0])
    rel_slope = slope / (abs(float(np.mean(y))) or 1.0)
    if rel_slope > 0.002:
        trend = "increasing"
    elif rel_slope < -0.002:
        trend = "decreasing"
    else:
        trend = "stable"

    centred = y - y.mean()
    denom = float(np.sum(centred ** 2)) or 1e-9
    best_lag, best_corr = None, 0.0
    for lag in range(2, len(y) // 2):
        corr = float(np.sum(centred[:-lag] * centred[lag:]) / denom)
        if corr > best_corr:
            best_lag, best_corr = lag, corr
    seasonal = best_lag is not None and best_corr > 0.5

    mean = float(np.mean(y))
    cv = float(np.std(y) / mean) if mean else 0.0
    return {
        "trend": trend,
        "slope_per_step": round(slope, 4),
        "volatility": "high" if cv > 0.3 else "medium" if cv > 0.1 else "low",
        "coefficient_of_variation": round(cv, 3),
        "seasonality_period": best_lag if seasonal else None,
        "seasonality_strength": round(best_corr, 3) if seasonal else 0.0,
    }
