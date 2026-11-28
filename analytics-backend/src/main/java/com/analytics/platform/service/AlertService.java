package com.analytics.platform.service;

import com.analytics.platform.model.Alert;
import com.analytics.platform.repository.AlertDocument;
import com.analytics.platform.repository.AlertRepository;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

/** Stores alerts raised by the alerting-service and fans them out to dashboards in real time. */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final Sinks.Many<Alert> sink = Sinks.many().multicast().directBestEffort();
    private final AlertRepository repository;

    public AlertService(AlertRepository repository) {
        this.repository = repository;
    }

    public Mono<Alert> publish(Alert incoming) {
        Alert alert = new Alert(
                incoming.id() != null ? incoming.id() : UUID.randomUUID().toString(),
                incoming.ruleId(), incoming.metricName(), incoming.severity(), incoming.message(),
                incoming.value(), incoming.threshold(),
                incoming.timestamp() != null ? incoming.timestamp() : Instant.now());
        return repository.save(AlertDocument.from(alert))
                .map(AlertDocument::toAlert)
                .doOnNext(saved -> {
                    log.info("ALERT [{}] {}", saved.severity(), saved.message());
                    synchronized (sink) {
                        sink.tryEmitNext(saved);
                    }
                });
    }

    public Flux<Alert> stream() {
        return sink.asFlux();
    }

    public Flux<Alert> recent() {
        return repository.findTop50ByOrderByTimestampDesc().map(AlertDocument::toAlert);
    }
}
