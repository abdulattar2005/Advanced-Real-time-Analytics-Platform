package com.analytics.platform.service;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.SearchResults;
import com.analytics.platform.repository.MetricSearchDocument;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ReactiveElasticsearchOperations;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/** Full-text, fuzzy and filtered search over every stored metric (Elasticsearch). */
@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    private final ReactiveElasticsearchOperations operations;

    public SearchService(ReactiveElasticsearchOperations operations) {
        this.operations = operations;
    }

    public Mono<SearchResults> search(String query, int page, int size, String source) {
        boolean blank = query == null || query.isBlank();
        NativeQuery nativeQuery = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> {
                    if (blank) {
                        b.must(m -> m.matchAll(a -> a));
                    } else {
                        b.must(m -> m.multiMatch(mm -> mm
                                .query(query)
                                .fields("name^3", "description", "tags")
                                .fuzziness("AUTO")));
                    }
                    if (source != null && !source.isBlank()) {
                        b.filter(f -> f.term(t -> t.field("source").value(source)));
                    }
                    return b;
                }))
                .withSort(Sort.by(Sort.Direction.DESC, "timestamp"))
                .withPageable(PageRequest.of(page, size))
                .build();

        return operations.searchForPage(nativeQuery, MetricSearchDocument.class)
                .map(result -> new SearchResults(
                        blank ? "" : query,
                        page,
                        result.getTotalElements(),
                        result.getContent().stream().map(hit -> hit.getContent().toMetric()).toList()))
                .onErrorResume(e -> {
                    log.warn("Search failed: {}", e.getMessage());
                    return Mono.just(new SearchResults(blank ? "" : query, page, 0, List.<Metric>of()));
                });
    }

    /** Autocomplete: distinct metric names that start with the typed prefix. */
    public Mono<List<String>> suggest(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return Mono.just(List.of());
        }
        NativeQuery nativeQuery = NativeQuery.builder()
                .withQuery(q -> q.matchPhrasePrefix(m -> m.field("name").query(prefix)))
                .withPageable(PageRequest.of(0, 50))
                .build();
        return operations.search(nativeQuery, MetricSearchDocument.class)
                .map(hit -> hit.getContent().name)
                .distinct()
                .take(10)
                .collectList()
                .onErrorReturn(List.of());
    }
}
