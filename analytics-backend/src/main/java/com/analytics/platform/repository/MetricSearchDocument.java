package com.analytics.platform.repository;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.MetricSourceType;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

/** Elasticsearch representation of a metric (full-text searchable). */
@Document(indexName = "metrics", createIndex = false)
public class MetricSearchDocument {
    @Id
    public String id;
    @Field(type = FieldType.Text)
    public String name;
    @Field(type = FieldType.Text)
    public String description;
    @Field(type = FieldType.Keyword)
    public String source;
    @Field(type = FieldType.Double)
    public double value;
    @Field(type = FieldType.Keyword)
    public String unit;
    @Field(type = FieldType.Keyword)
    public List<String> tags;
    @Field(type = FieldType.Date, format = DateFormat.date_optional_time)
    public Instant timestamp;

    public static MetricSearchDocument from(Metric m) {
        MetricSearchDocument d = new MetricSearchDocument();
        d.id = m.id(); d.name = m.name(); d.description = m.description();
        d.source = m.source() == null ? null : m.source().name();
        d.value = m.value(); d.unit = m.unit(); d.tags = m.tags(); d.timestamp = m.timestamp();
        return d;
    }

    public Metric toMetric() {
        return new Metric(id, name, description,
                source == null ? null : MetricSourceType.valueOf(source), value, unit, tags, timestamp);
    }
}
