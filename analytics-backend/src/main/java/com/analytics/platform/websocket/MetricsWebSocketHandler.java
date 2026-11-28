package com.analytics.platform.websocket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.analytics.platform.model.Metric;
import com.analytics.platform.service.MetricStreamService;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketMessage;
import org.springframework.web.reactive.socket.WebSocketSession;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * ws://host/ws/metrics?token=JWT[&names=cpu_usage,error_rate]
 * Pushes every metric as a JSON text frame (used by the React Native app and any WebSocket client).
 */
@Component
public class MetricsWebSocketHandler implements WebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(MetricsWebSocketHandler.class);

    private final MetricStreamService streamService;
    private final ObjectMapper mapper;

    public MetricsWebSocketHandler(MetricStreamService streamService, ObjectMapper mapper) {
        this.streamService = streamService;
        this.mapper = mapper;
    }

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        String names = UriComponentsBuilder.fromUri(session.getHandshakeInfo().getUri())
                .build().getQueryParams().getFirst("names");
        Set<String> filter = names == null ? Set.of()
                : Arrays.stream(names.split(",")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());

        Flux<WebSocketMessage> outbound = streamService.stream(filter)
                .map(metric -> session.textMessage(toJson(metric)))
                .doOnSubscribe(s -> log.info("WebSocket client connected: {}", session.getId()))
                .doFinally(signal -> log.info("WebSocket client disconnected: {} ({})", session.getId(), signal));

        // send() completes when the stream ends; receive() drains client frames and detects the close.
        return session.send(outbound).and(session.receive().then());
    }

    private String toJson(Metric metric) {
        try {
            return mapper.writeValueAsString(metric);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
