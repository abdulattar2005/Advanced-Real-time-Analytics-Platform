package com.analytics.platform.service;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.MetricSourceType;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Business metrics from PostgreSQL (reactive R2DBC): revenue and orders in the last minute. */
@Component
public class SqlMetricSource implements MetricSource {

    private static final Logger log = LoggerFactory.getLogger(SqlMetricSource.class);

    private static final String SQL = """
            SELECT COALESCE(SUM(amount), 0) AS revenue, COUNT(*) AS orders
            FROM transactions
            WHERE created_at > NOW() - INTERVAL '1 minute' AND status = 'COMPLETED'
            """;

    private final DatabaseClient db;
    private final Duration interval;

    public SqlMetricSource(DatabaseClient db, @Value("${app.sources.sql-interval-seconds}") long seconds) {
        this.db = db;
        this.interval = Duration.ofSeconds(seconds);
    }

    @Override
    public String name() { return "postgresql"; }

    @Override
    public Flux<Metric> metrics() {
        return Flux.interval(interval).onBackpressureDrop()
                .concatMap(tick -> query().onErrorResume(e -> {
                    log.warn("SQL source unavailable: {}", e.getMessage());
                    return Mono.empty();
                }))
                .flatMapIterable(v -> List.of(
                        Metric.of("sql_revenue_1m", "Revenue from completed transactions in the last minute",
                                MetricSourceType.SQL, v[0], "USD", "business", "sales"),
                        Metric.of("sql_orders_1m", "Completed transactions in the last minute",
                                MetricSourceType.SQL, v[1], "orders", "business", "sales")));
    }

    private Mono<double[]> query() {
        return db.sql(SQL)
                .map((row, meta) -> new double[]{
                        ((Number) row.get("revenue")).doubleValue(),
                        ((Number) row.get("orders")).doubleValue()})
                .one();
    }
}
