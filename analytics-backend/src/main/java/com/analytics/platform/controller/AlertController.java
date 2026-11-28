package com.analytics.platform.controller;

import com.analytics.platform.model.Alert;
import com.analytics.platform.service.AlertService;
import java.time.Duration;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public Flux<Alert> recent() {
        return alertService.recent();
    }

    /** Called by the alerting-service when a rule fires. */
    @PostMapping
    public Mono<Alert> raise(@RequestBody Alert alert) {
        return alertService.publish(alert);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Alert>> stream() {
        Flux<ServerSentEvent<Alert>> events = alertService.stream()
                .map(a -> ServerSentEvent.<Alert>builder(a).id(a.id()).event("alert").build());
        Flux<ServerSentEvent<Alert>> heartbeat = Flux.interval(Duration.ofSeconds(15))
                .map(i -> ServerSentEvent.<Alert>builder().comment("keep-alive").build());
        return Flux.merge(events, heartbeat);
    }
}
