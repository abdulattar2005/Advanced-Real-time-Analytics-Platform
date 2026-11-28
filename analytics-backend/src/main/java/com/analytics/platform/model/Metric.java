package com.analytics.platform.model;

import java.time.Instant;
import java.util.List;

/** A single data point flowing through the platform. */
public record Metric(
        String id,
        String name,
        String description,
        MetricSourceType source,
        double value,
        String unit,
        List<String> tags,
        Instant timestamp) {

    public static Metric of(String name, String description, MetricSourceType source,
                            double value, String unit, String... tags) {
        return new Metric(java.util.UUID.randomUUID().toString(), name, description, source,
                Math.round(value * 100.0) / 100.0, unit, List.of(tags), Instant.now());
    }
}
