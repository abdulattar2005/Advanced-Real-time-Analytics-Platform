package com.analytics.platform.service;

import static org.mockito.Mockito.mock;

import com.analytics.platform.model.Metric;
import com.analytics.platform.model.MetricSourceType;
import com.analytics.platform.repository.MetricHistoryRepository;
import com.analytics.platform.repository.MetricSearchRepository;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class MetricStreamServiceTest {

    private MetricStreamService newService() {
        return new MetricStreamService(List.of(), mock(MetricHistoryRepository.class),
                mock(MetricSearchRepository.class), 10, 1);
    }

    @Test
    void subscribersReceivePublishedMetricsAndFilterByName() {
        MetricStreamService service = newService();
        Metric cpu = Metric.of("cpu_usage", "cpu", MetricSourceType.SIMULATED, 55, "%");
        Metric mem = Metric.of("memory_usage", "mem", MetricSourceType.SIMULATED, 70, "%");

        StepVerifier.create(service.stream(Set.of("cpu_usage")).take(1))
                .then(() -> { service.publish(mem); service.publish(cpu); })
                .expectNext(cpu)
                .expectComplete()
                .verify(Duration.ofSeconds(2));
    }

    @Test
    void latestKeepsOnlyNewestValuePerMetric() {
        MetricStreamService service = newService();
        service.publish(Metric.of("cpu_usage", "cpu", MetricSourceType.SIMULATED, 10, "%"));
        Metric newest = Metric.of("cpu_usage", "cpu", MetricSourceType.SIMULATED, 20, "%");
        service.publish(newest);

        org.junit.jupiter.api.Assertions.assertEquals(List.of(newest), List.copyOf(service.latest()));
    }
}
