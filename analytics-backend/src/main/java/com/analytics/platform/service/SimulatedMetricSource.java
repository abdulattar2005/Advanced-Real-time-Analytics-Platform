package com.analytics.platform.service;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.MetricSourceType;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/** Generates realistic application/system metrics every second (sine baseline + noise + rare spikes). */
@Component
@ConditionalOnProperty(name = "app.simulation.enabled", havingValue = "true", matchIfMissing = true)
public class SimulatedMetricSource implements MetricSource {

    @Override
    public String name() { return "simulation"; }

    @Override
    public Flux<Metric> metrics() {
        return Flux.interval(Duration.ofSeconds(1)).onBackpressureDrop().flatMapIterable(this::generate);
    }

    private List<Metric> generate(long tick) {
        double wave = Math.sin(tick / 30.0);
        double cpu = clamp(45 + 20 * wave + noise(4) + spike(35), 1, 100);
        double mem = clamp(60 + 8 * Math.sin(tick / 90.0) + noise(1.5), 1, 100);
        double rps = Math.max(0, 420 + 150 * wave + noise(25) + spike(400));
        double latency = Math.max(5, 120 + 40 * wave + noise(10) + spike(300));
        double users = Math.max(0, 1800 + 600 * wave + noise(40));
        double errors = clamp(0.8 + noise(0.2) + spike(6), 0, 100);
        double conversion = clamp(3.2 + 0.6 * wave + noise(0.15), 0, 100);
        return List.of(
                Metric.of("cpu_usage", "CPU utilisation of application servers", MetricSourceType.SIMULATED, cpu, "%", "system", "infrastructure"),
                Metric.of("memory_usage", "Memory utilisation of application servers", MetricSourceType.SIMULATED, mem, "%", "system", "infrastructure"),
                Metric.of("requests_per_second", "HTTP requests handled per second", MetricSourceType.SIMULATED, rps, "req/s", "traffic", "application"),
                Metric.of("response_time_ms", "Average API response time", MetricSourceType.SIMULATED, latency, "ms", "performance", "application"),
                Metric.of("active_users", "Users currently active on the platform", MetricSourceType.SIMULATED, users, "users", "users", "engagement"),
                Metric.of("error_rate", "Share of requests ending in an error", MetricSourceType.SIMULATED, errors, "%", "reliability", "application"),
                Metric.of("conversion_rate", "Visitors converting to customers", MetricSourceType.SIMULATED, conversion, "%", "business", "engagement"));
    }

    private static double noise(double amplitude) {
        return ThreadLocalRandom.current().nextGaussian() * amplitude;
    }

    /** ~1% of the points are anomalies so the alerting and anomaly-detection features have something to find. */
    private static double spike(double size) {
        return ThreadLocalRandom.current().nextDouble() < 0.01 ? size : 0;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.min(hi, Math.max(lo, v));
    }
}
