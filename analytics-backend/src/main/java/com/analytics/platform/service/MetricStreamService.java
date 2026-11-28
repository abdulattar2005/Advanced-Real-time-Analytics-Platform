package com.analytics.platform.service;

import com.analytics.platform.model.Metric;
import com.analytics.platform.repository.MetricDocument;
import com.analytics.platform.repository.MetricHistoryRepository;
import com.analytics.platform.repository.MetricSearchDocument;
import com.analytics.platform.repository.MetricSearchRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.util.retry.Retry;

/**
 * Heart of the platform: merges every {@link MetricSource} into one hot stream that is
 * (1) pushed to all subscribers (SSE / WebSocket) and (2) batched into MongoDB and Elasticsearch.
 */
@Service
public class MetricStreamService {

    private static final Logger log = LoggerFactory.getLogger(MetricStreamService.class);

    private final Sinks.Many<Metric> sink = Sinks.many().multicast().directBestEffort();
    private final Map<String, Metric> latest = new ConcurrentHashMap<>();

    private final List<MetricSource> sources;
    private final MetricHistoryRepository history;
    private final MetricSearchRepository searchRepository;
    private final int batchSize;
    private final Duration maxWait;

    private Disposable sourceSubscription;
    private Disposable persistenceSubscription;

    public MetricStreamService(List<MetricSource> sources,
                               MetricHistoryRepository history,
                               MetricSearchRepository searchRepository,
                               @Value("${app.history.persist-batch-size}") int batchSize,
                               @Value("${app.history.persist-max-wait-seconds}") long maxWaitSeconds) {
        this.sources = sources;
        this.history = history;
        this.searchRepository = searchRepository;
        this.batchSize = batchSize;
        this.maxWait = Duration.ofSeconds(maxWaitSeconds);
    }

    @PostConstruct
    void start() {
        log.info("Starting metric sources: {}", sources.stream().map(MetricSource::name).toList());
        sourceSubscription = Flux.merge(sources.stream().map(MetricSource::metrics).toList())
                .retryWhen(Retry.backoff(Long.MAX_VALUE, Duration.ofSeconds(1)).maxBackoff(Duration.ofSeconds(30)))
                .subscribe(this::publish, e -> log.error("Metric sources terminated", e));

        persistenceSubscription = sink.asFlux()
                .onBackpressureBuffer(50_000)
                .bufferTimeout(batchSize, maxWait, true)
                .concatMap(this::persist)
                .subscribe(null, e -> log.error("Persistence pipeline terminated", e));
    }

    @PreDestroy
    void stop() {
        if (sourceSubscription != null) sourceSubscription.dispose();
        if (persistenceSubscription != null) persistenceSubscription.dispose();
    }

    /** Push a metric to every subscriber and remember it as the latest value for its name. */
    public synchronized void publish(Metric metric) {
        latest.put(metric.name(), metric);
        sink.tryEmitNext(metric);
    }

    public void ingest(Collection<Metric> metrics) {
        metrics.forEach(this::publish);
    }

    /** Live stream, optionally restricted to a set of metric names. */
    public Flux<Metric> stream(Set<String> names) {
        Flux<Metric> flux = sink.asFlux();
        if (names == null || names.isEmpty()) {
            return flux;
        }
        return flux.filter(m -> names.contains(m.name()));
    }

    public Collection<Metric> latest() {
        return new ArrayList<>(latest.values());
    }

    public Flux<Metric> history(String name, Duration window) {
        return history.findByNameAndTimestampAfterOrderByTimestampAsc(name, Instant.now().minus(window))
                .map(MetricDocument::toMetric);
    }

    private Mono<Void> persist(List<Metric> batch) {
        Mono<Void> mongo = history.saveAll(batch.stream().map(MetricDocument::from).toList())
                .then()
                .onErrorResume(e -> {
                    log.warn("Could not persist {} metrics to MongoDB: {}", batch.size(), e.getMessage());
                    return Mono.empty();
                });
        Mono<Void> elastic = searchRepository.saveAll(batch.stream().map(MetricSearchDocument::from).toList())
                .then()
                .onErrorResume(e -> {
                    log.warn("Could not index {} metrics in Elasticsearch: {}", batch.size(), e.getMessage());
                    return Mono.empty();
                });
        return Mono.when(mongo, elastic);
    }
}
