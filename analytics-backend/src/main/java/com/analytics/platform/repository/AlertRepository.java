package com.analytics.platform.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface AlertRepository extends ReactiveMongoRepository<AlertDocument, String> {
    Flux<AlertDocument> findTop50ByOrderByTimestampDesc();
}
