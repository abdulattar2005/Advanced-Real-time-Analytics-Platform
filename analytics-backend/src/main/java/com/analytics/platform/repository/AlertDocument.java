package com.analytics.platform.repository;

import com.analytics.platform.model.Alert;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "alerts")
public class AlertDocument {
    @Id
    public String id;
    public String ruleId;
    public String metricName;
    public String severity;
    public String message;
    public double value;
    public double threshold;
    public Instant timestamp;

    public static AlertDocument from(Alert a) {
        AlertDocument d = new AlertDocument();
        d.id = a.id(); d.ruleId = a.ruleId(); d.metricName = a.metricName(); d.severity = a.severity();
        d.message = a.message(); d.value = a.value(); d.threshold = a.threshold(); d.timestamp = a.timestamp();
        return d;
    }

    public Alert toAlert() {
        return new Alert(id, ruleId, metricName, severity, message, value, threshold, timestamp);
    }
}
