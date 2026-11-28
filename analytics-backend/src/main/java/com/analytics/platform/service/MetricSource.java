package com.analytics.platform.service;

import com.analytics.platform.model.Metric;
import reactor.core.publisher.Flux;

/** A producer of metrics. Every data source (simulation, SQL, NoSQL, API...) implements this. */
public interface MetricSource {
    String name();
    Flux<Metric> metrics();
}
