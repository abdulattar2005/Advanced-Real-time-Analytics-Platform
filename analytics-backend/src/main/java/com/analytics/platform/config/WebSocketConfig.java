package com.analytics.platform.config;

import com.analytics.platform.websocket.MetricsWebSocketHandler;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.HandlerMapping;
import org.springframework.web.reactive.handler.SimpleUrlHandlerMapping;

@Configuration
public class WebSocketConfig {

    @Bean
    public HandlerMapping webSocketMapping(MetricsWebSocketHandler handler) {
        return new SimpleUrlHandlerMapping(Map.of("/ws/metrics", handler), -1);
    }
}
