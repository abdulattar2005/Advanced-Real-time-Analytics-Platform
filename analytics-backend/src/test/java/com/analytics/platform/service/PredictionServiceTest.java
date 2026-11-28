package com.analytics.platform.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.MetricSourceType;
import com.analytics.platform.model.PredictionResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PredictionServiceTest {

    @Test
    void localForecastContinuesALinearTrend() {
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        List<Metric> history = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            history.add(new Metric("id" + i, "requests", "d", MetricSourceType.SIMULATED,
                    100 + 10 * i, "req/s", List.of(), start.plusSeconds(i)));
        }
        PredictionResult result = PredictionService.localForecast("requests", history, 3);

        assertEquals(3, result.forecast().size());
        assertEquals(200.0, result.forecast().get(0).value(), 0.01);
        assertEquals(220.0, result.forecast().get(2).value(), 0.01);
        assertTrue(result.forecast().get(0).timestamp().isAfter(history.get(9).timestamp()));
    }
}
