package com.analytics.platform.repository;

import java.time.Instant;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface MetricHistoryRepository extends ReactiveMongoRepository<MetricDocument, String> {
    Flux<MetricDocument> findByNameAndTimestampAfterOrderByTimestampAsc(String name, Instant after);
}
