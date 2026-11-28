package com.analytics.platform.service;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.PredictionRequest;
import com.analytics.platform.model.PredictionResult;
import com.analytics.platform.model.PredictionResult.Point;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/**
 * Trend prediction. Delegates to the Python ml-models service (Holt-Winters / regression ensemble) and
 * falls back to a local least-squares forecast when that service is unreachable.
 */
@Service
public class PredictionService {

    private static final Logger log = LoggerFactory.getLogger(PredictionService.class);
    private static final Duration HISTORY_WINDOW = Duration.ofMinutes(30);

    public record MlResponse(String metric, String model, List<Point> forecast) {}

    private final MetricStreamService streamService;
    private final WebClient mlClient;

    public PredictionService(MetricStreamService streamService, WebClient.Builder builder,
                             @Value("${app.ml.base-url}") String mlBaseUrl) {
        this.streamService = streamService;
        this.mlClient = builder.baseUrl(mlBaseUrl).build();
    }

    public Mono<PredictionResult> predict(PredictionRequest request) {
        int horizon = request.horizonOrDefault();
        return streamService.history(request.metricName(), HISTORY_WINDOW).collectList()
                .flatMap(history -> {
                    if (history.size() < 5) {
                        return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "Not enough history for metric '" + request.metricName() + "' (need at least 5 points)"));
                    }
                    return callMlService(request.metricName(), history, horizon)
                            .onErrorResume(e -> {
                                log.warn("ML service unavailable ({}), using local forecast", e.getMessage());
                                return Mono.just(localForecast(request.metricName(), history, horizon));
                            });
                });
    }

    private Mono<PredictionResult> callMlService(String name, List<Metric> history, int horizon) {
        List<Map<String, Object>> points = history.stream()
                .map(m -> Map.<String, Object>of("timestamp", m.timestamp().toString(), "value", m.value()))
                .toList();
        Map<String, Object> body = Map.of("metric", name, "points", points, "horizon", horizon);
        return mlClient.post().uri("/predict/trend").bodyValue(body)
                .retrieve().bodyToMono(MlResponse.class)
                .timeout(Duration.ofSeconds(3))
                .map(r -> new PredictionResult(name, r.model(), r.forecast(), null));
    }

    /** Ordinary least squares over the sample index; each forecast step equals the mean sampling interval. */
    static PredictionResult localForecast(String name, List<Metric> history, int horizon) {
        int n = history.size();
        double sumX = 0, sumY = 0, sumXY = 0, sumXX = 0;
        for (int i = 0; i < n; i++) {
            double y = history.get(i).value();
            sumX += i; sumY += y; sumXY += i * y; sumXX += (double) i * i;
        }
        double denominator = n * sumXX - sumX * sumX;
        double slope = denominator == 0 ? 0 : (n * sumXY - sumX * sumY) / denominator;
        double intercept = (sumY - slope * sumX) / n;

        Instant first = history.get(0).timestamp();
        Instant last = history.get(n - 1).timestamp();
        long stepMillis = Math.max(1000, Duration.between(first, last).toMillis() / Math.max(1, n - 1));

        List<Point> forecast = new ArrayList<>(horizon);
        for (int h = 1; h <= horizon; h++) {
            double value = intercept + slope * (n - 1 + h);
            forecast.add(new Point(last.plusMillis(stepMillis * h), Math.round(value * 100.0) / 100.0));
        }
        return new PredictionResult(name, "local-linear-regression", forecast,
                "Fallback model used because the ML service was unreachable");
    }
}
