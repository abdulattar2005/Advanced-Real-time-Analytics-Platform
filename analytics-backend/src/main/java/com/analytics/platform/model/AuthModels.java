package com.analytics.platform.model;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public final class AuthModels {
    private AuthModels() {}
    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    public record TokenResponse(String token, String tokenType, long expiresInSeconds, List<String> roles) {}
}
