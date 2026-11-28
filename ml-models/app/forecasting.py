"""Time-series forecasting: Holt's linear trend + least-squares ensemble with prediction intervals."""
from __future__ import annotations

from dataclasses import dataclass

import numpy as np


@dataclass
class Forecast:
    values: list[float]
    lower: list[float]
    upper: list[float]
    model: str


def _holt(y: np.ndarray, alpha: float, beta: float) -> tuple[float, float, np.ndarray]:
    """Holt's double exponential smoothing. Returns level, trend and one-step-ahead fitted values."""
    level, trend = y[0], (y[1] - y[0]) if len(y) > 1 else 0.0
    fitted = np.empty_like(y)
    fitted[0] = y[0]
    for t in range(1, len(y)):
        fitted[t] = level + trend
        new_level = alpha * y[t] + (1 - alpha) * (level + trend)
        trend = beta * (new_level - level) + (1 - beta) * trend
        level = new_level
    return level, trend, fitted


def _fit_holt(y: np.ndarray) -> tuple[float, float, np.ndarray]:
    """Small grid search over smoothing parameters, minimising squared one-step error."""
    best = None
    for alpha in (0.2, 0.4, 0.6, 0.8):
        for beta in (0.05, 0.1, 0.3):
            level, trend, fitted = _holt(y, alpha, beta)
            sse = float(np.sum((y[1:] - fitted[1:]) ** 2))
            if best is None or sse < best[0]:
                best = (sse, level, trend, fitted)
    assert best is not None
    return best[1], best[2], best[3]


def _linear(y: np.ndarray, horizon: int) -> tuple[np.ndarray, np.ndarray]:
    x = np.arange(len(y))
    slope, intercept = np.polyfit(x, y, 1)
    fitted = intercept + slope * x
    future = intercept + slope * np.arange(len(y), len(y) + horizon)
    return future, fitted


def forecast(values: list[float], horizon: int) -> Forecast:
    """Forecast `horizon` steps ahead. Needs at least 5 observations."""
    y = np.asarray(values, dtype=float)
    if len(y) < 5:
        raise ValueError("at least 5 observations are required")
    if horizon < 1:
        raise ValueError("horizon must be >= 1")

    level, trend, holt_fitted = _fit_holt(y)
    steps = np.arange(1, horizon + 1)
    holt_future = level + trend * steps
    lin_future, lin_fitted = _linear(y, horizon)

    # Weight the models by their inverse in-sample error.
    holt_err = float(np.mean((y[1:] - holt_fitted[1:]) ** 2)) + 1e-9
    lin_err = float(np.mean((y - lin_fitted) ** 2)) + 1e-9
    w_holt = (1 / holt_err) / ((1 / holt_err) + (1 / lin_err))
    blended = w_holt * holt_future + (1 - w_holt) * lin_future

    # Residual std of the blend gives a simple prediction interval that widens with the horizon.
    resid = y[1:] - (w_holt * holt_fitted[1:] + (1 - w_holt) * lin_fitted[1:])
    sigma = float(np.std(resid)) or 1e-9
    spread = 1.96 * sigma * np.sqrt(1 + steps / len(y))

    return Forecast(
        values=[round(float(v), 2) for v in blended],
        lower=[round(float(v), 2) for v in blended - spread],
        upper=[round(float(v), 2) for v in blended + spread],
        model=f"holt+linear-ensemble(w_holt={w_holt:.2f})",
    )
