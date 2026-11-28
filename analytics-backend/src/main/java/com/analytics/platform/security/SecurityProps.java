package com.analytics.platform.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security")
public record SecurityProps(
        String jwtSecret,
        long jwtTtlMinutes,
        List<UserProps> users,
        int rateLimitPerMinute,
        List<String> allowedOrigins) {

    public record UserProps(String username, String password, List<String> roles) {}
}
