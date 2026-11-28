package com.analytics.platform.service;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.MetricSourceType;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** User-behaviour metrics from MongoDB: events and purchases captured by the data pipeline. */
@Component
public class MongoMetricSource implements MetricSource {

    private static final Logger log = LoggerFactory.getLogger(MongoMetricSource.class);
    private static final String COLLECTION = "user_events";

    private final ReactiveMongoTemplate mongo;
    private final Duration interval;

    public MongoMetricSource(ReactiveMongoTemplate mongo, @Value("${app.sources.mongo-interval-seconds}") long seconds) {
        this.mongo = mongo;
        this.interval = Duration.ofSeconds(seconds);
    }

    @Override
    public String name() { return "mongodb"; }

    @Override
    public Flux<Metric> metrics() {
        return Flux.interval(interval).onBackpressureDrop()
                .concatMap(tick -> counts().onErrorResume(e -> {
                    log.warn("MongoDB source unavailable: {}", e.getMessage());
                    return Mono.empty();
                }))
                .flatMapIterable(c -> List.of(
                        Metric.of("mongo_user_events_1m", "User interaction events in the last minute",
                                MetricSourceType.NOSQL, c[0], "events", "users", "engagement"),
                        Metric.of("mongo_purchases_1m", "Purchase events in the last minute",
                                MetricSourceType.NOSQL, c[1], "events", "users", "business")));
    }

    private Mono<double[]> counts() {
        Instant since = Instant.now().minusSeconds(60);
        Query all = Query.query(Criteria.where("timestamp").gte(since));
        Query purchases = Query.query(Criteria.where("timestamp").gte(since).and("type").is("purchase"));
        return Mono.zip(mongo.count(all, COLLECTION), mongo.count(purchases, COLLECTION))
                .map(t -> new double[]{t.getT1(), t.getT2()});
    }
}
