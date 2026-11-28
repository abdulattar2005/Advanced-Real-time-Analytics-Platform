package com.analytics.platform.model;

import java.time.Instant;

public record Alert(
        String id,
        String ruleId,
        String metricName,
        String severity,
        String message,
        double value,
        double threshold,
        Instant timestamp) {}
