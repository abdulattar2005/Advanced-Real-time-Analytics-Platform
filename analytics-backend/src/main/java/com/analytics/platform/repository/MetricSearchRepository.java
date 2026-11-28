package com.analytics.platform.repository;

import org.springframework.data.elasticsearch.repository.ReactiveElasticsearchRepository;

public interface MetricSearchRepository extends ReactiveElasticsearchRepository<MetricSearchDocument, String> {
}
