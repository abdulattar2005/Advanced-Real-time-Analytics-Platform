package com.analytics.platform.repository;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.MetricSourceType;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** MongoDB representation of a stored metric (history). */
@Document(collection = "metric_history")
@CompoundIndex(name = "name_ts", def = "{'name': 1, 'timestamp': -1}")
public class MetricDocument {
    @Id
    public String id;
    public String name;
    public String description;
    public MetricSourceType source;
    public double value;
    public String unit;
    public List<String> tags;
    /** History is kept for 7 days (TTL index). */
    @Indexed(name = "ttl_timestamp", expireAfterSeconds = 604800)
    public Instant timestamp;

    public static MetricDocument from(Metric m) {
        MetricDocument d = new MetricDocument();
        d.id = m.id(); d.name = m.name(); d.description = m.description(); d.source = m.source();
        d.value = m.value(); d.unit = m.unit(); d.tags = m.tags(); d.timestamp = m.timestamp();
        return d;
    }

    public Metric toMetric() {
        return new Metric(id, name, description, source, value, unit, tags, timestamp);
    }
}
