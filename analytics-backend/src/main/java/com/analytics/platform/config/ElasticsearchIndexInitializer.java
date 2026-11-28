package com.analytics.platform.config;

import com.analytics.platform.repository.MetricSearchDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.elasticsearch.core.ReactiveElasticsearchOperations;
import org.springframework.data.elasticsearch.core.index.ReactiveIndexOperations;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Creates the "metrics" index with mapping when it does not exist yet. The search-service folder ships
 * a richer index template (synonyms, ILM); this runner is a safe fallback so the app works standalone.
 * Elasticsearch being down never prevents the application from starting.
 */
@Component
public class ElasticsearchIndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchIndexInitializer.class);

    private final ReactiveElasticsearchOperations operations;

    public ElasticsearchIndexInitializer(ReactiveElasticsearchOperations operations) {
        this.operations = operations;
    }

    @Override
    public void run(ApplicationArguments args) {
        ReactiveIndexOperations indexOps = operations.indexOps(MetricSearchDocument.class);
        indexOps.exists()
                .flatMap(exists -> exists ? Mono.just(true) : indexOps.createWithMapping())
                .doOnSuccess(ok -> log.info("Elasticsearch index 'metrics' is ready"))
                .doOnError(e -> log.warn("Elasticsearch not reachable, search disabled until it is: {}", e.getMessage()))
                .onErrorResume(e -> Mono.empty())
                .subscribe();
    }
}
