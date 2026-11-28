package com.analytics.platform.model;

import java.time.Instant;
import java.util.List;

public record PredictionResult(String metricName, String model, List<Point> forecast, String note) {
    public record Point(Instant timestamp, double value) {}
}
