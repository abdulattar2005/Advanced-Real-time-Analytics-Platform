package com.analytics.platform.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Batch of metrics pushed by the data pipeline. */
public record IngestRequest(@NotEmpty @Size(max = 1000) List<@Valid IngestItem> metrics) {
    public record IngestItem(@NotBlank String name, String description, String unit,
                             double value, List<String> tags, String source) {}
}
