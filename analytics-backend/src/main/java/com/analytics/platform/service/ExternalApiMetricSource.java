package com.analytics.platform.service;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.MetricSourceType;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.util.retry.Retry;

/** Third-party / IoT data fetched over HTTP with a non-blocking WebClient and retry with back-off. */
@Component
public class ExternalApiMetricSource implements MetricSource {

    private static final Logger log = LoggerFactory.getLogger(ExternalApiMetricSource.class);

    public record ExternalMetric(String name, String description, double value, String unit, List<String> tags) {}

    private final WebClient webClient;
    private final Duration interval;

    public ExternalApiMetricSource(WebClient.Builder builder,
                                   @Value("${app.sources.external-base-url}") String baseUrl,
                                   @Value("${app.sources.external-interval-seconds}") long seconds) {
        this.webClient = builder.baseUrl(baseUrl).build();
        this.interval = Duration.ofSeconds(seconds);
    }

    @Override
    public String name() { return "external-api"; }

    @Override
    public Flux<Metric> metrics() {
        return Flux.interval(interval).onBackpressureDrop()
                .concatMap(tick -> webClient.get()
                        .uri("/external/metrics")
                        .retrieve()
                        .bodyToFlux(ExternalMetric.class)
                        .timeout(Duration.ofSeconds(5))
                        .retryWhen(Retry.backoff(3, Duration.ofSeconds(1)))
                        .onErrorResume(e -> {
                            log.warn("External API unavailable: {}", e.getMessage());
                            return Flux.empty();
                        }))
                .map(m -> Metric.of(m.name(), m.description(), MetricSourceType.EXTERNAL_API, m.value(), m.unit(),
                        m.tags() == null ? new String[0] : m.tags().toArray(new String[0])));
    }
}
