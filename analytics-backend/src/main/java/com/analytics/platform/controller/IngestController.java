package com.analytics.platform.controller;

import com.analytics.platform.model.IngestRequest;
import com.analytics.platform.model.Metric;
import com.analytics.platform.model.MetricSourceType;
import com.analytics.platform.service.MetricStreamService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Entry point for the data pipeline (Kafka consumer) and other trusted services. */
@RestController
@RequestMapping("/api/ingest")
public class IngestController {

    private final MetricStreamService streamService;

    public IngestController(MetricStreamService streamService) {
        this.streamService = streamService;
    }

    @PostMapping("/metrics")
    public Map<String, Integer> ingest(@Valid @RequestBody IngestRequest request) {
        List<Metric> metrics = request.metrics().stream()
                .map(i -> new Metric(UUID.randomUUID().toString(), i.name(), i.description(), parse(i.source()),
                        i.value(), i.unit(), i.tags() == null ? List.of() : i.tags(), Instant.now()))
                .toList();
        streamService.ingest(metrics);
        return Map.of("accepted", metrics.size());
    }

    private static MetricSourceType parse(String source) {
        try {
            return source == null ? MetricSourceType.PIPELINE : MetricSourceType.valueOf(source.toUpperCase());
        } catch (IllegalArgumentException e) {
            return MetricSourceType.PIPELINE;
        }
    }
}
