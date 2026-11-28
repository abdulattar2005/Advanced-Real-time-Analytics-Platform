package com.analytics.platform.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/** Writes an audit line for every API call: who, what, and the (sanitised) query string. */
public class AuditLogFilter implements WebFilter {

    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (!path.startsWith("/api/") || path.startsWith("/api/auth/")) {
            return chain.filter(exchange);
        }
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .map(Authentication::getName)
                .defaultIfEmpty("anonymous")
                .doOnNext(user -> AUDIT.info("user={} method={} path={} query={}", user,
                        exchange.getRequest().getMethod(), path, sanitise(exchange.getRequest().getURI().getRawQuery())))
                .then(chain.filter(exchange));
    }

    /** Never write tokens into logs. */
    private static String sanitise(String query) {
        return query == null ? "" : query.replaceAll("token=[^&]*", "token=***");
    }
}
