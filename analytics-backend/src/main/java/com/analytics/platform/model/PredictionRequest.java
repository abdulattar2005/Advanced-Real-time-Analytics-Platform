package com.analytics.platform.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record PredictionRequest(
        @NotBlank String metricName,
        @Min(1) @Max(120) Integer horizon) {
    public int horizonOrDefault() { return horizon == null ? 30 : horizon; }
}
