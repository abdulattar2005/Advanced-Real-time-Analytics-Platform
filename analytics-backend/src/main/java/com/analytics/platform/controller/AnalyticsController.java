package com.analytics.platform.controller;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.PredictionRequest;
import com.analytics.platform.model.PredictionResult;
import com.analytics.platform.model.SearchResults;
import com.analytics.platform.service.MetricStreamService;
import com.analytics.platform.service.PredictionService;
import com.analytics.platform.service.SearchService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Duration;
import java.util.Collection;
import java.util.DoubleSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final MetricStreamService streamService;
    private final SearchService searchService;
    private final PredictionService predictionService;

    public AnalyticsController(MetricStreamService streamService, SearchService searchService,
                               PredictionService predictionService) {
        this.streamService = streamService;
        this.searchService = searchService;
        this.predictionService = predictionService;
    }

    /** Server-Sent Events: one event per metric, plus a keep-alive comment every 15 s. */
    @GetMapping(value = "/metrics/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Metric>> streamMetrics(@RequestParam(required = false) Set<String> names) {
        Flux<ServerSentEvent<Metric>> events = streamService.stream(names)
                .map(m -> ServerSentEvent.<Metric>builder(m).id(m.id()).event("metric").build());
        Flux<ServerSentEvent<Metric>> heartbeat = Flux.interval(Duration.ofSeconds(15))
                .map(i -> ServerSentEvent.<Metric>builder().comment("keep-alive").build());
        return Flux.merge(events, heartbeat);
    }

    /** Latest value of every known metric (initial dashboard snapshot). */
    @GetMapping("/metrics/latest")
    public Collection<Metric> latest() {
        return streamService.latest();
    }

    @GetMapping("/metrics/history")
    public Flux<Metric> history(@RequestParam String name,
                                @RequestParam(defaultValue = "15") @Min(1) @Max(1440) int minutes) {
        return streamService.history(name, Duration.ofMinutes(minutes));
    }

    /** min / max / average / latest for one metric over a time window. */
    @GetMapping("/summary")
    public Mono<Map<String, Object>> summary(@RequestParam String name,
                                             @RequestParam(defaultValue = "15") @Min(1) @Max(1440) int minutes) {
        return streamService.history(name, Duration.ofMinutes(minutes))
                .map(Metric::value)
                .collectList()
                .map(values -> {
                    DoubleSummaryStatistics s = values.stream().mapToDouble(Double::doubleValue).summaryStatistics();
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("name", name);
                    out.put("windowMinutes", minutes);
                    out.put("count", s.getCount());
                    out.put("min", s.getCount() == 0 ? null : s.getMin());
                    out.put("max", s.getCount() == 0 ? null : s.getMax());
                    out.put("average", s.getCount() == 0 ? null : Math.round(s.getAverage() * 100.0) / 100.0);
                    return out;
                });
    }

    @GetMapping("/search")
    public Mono<SearchResults> search(@RequestParam(defaultValue = "") String query,
                                      @RequestParam(defaultValue = "0") @Min(0) int page,
                                      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                      @RequestParam(required = false) String source) {
        return searchService.search(query, page, size, source);
    }

    @GetMapping("/search/suggest")
    public Mono<List<String>> suggest(@RequestParam String prefix) {
        return searchService.suggest(prefix);
    }

    @PostMapping("/predict")
    public Mono<PredictionResult> predict(@Valid @RequestBody PredictionRequest request) {
        return predictionService.predict(request);
    }
}
