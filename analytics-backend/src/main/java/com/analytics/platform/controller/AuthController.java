package com.analytics.platform.controller;

import com.analytics.platform.model.AuthModels.LoginRequest;
import com.analytics.platform.model.AuthModels.TokenResponse;
import com.analytics.platform.security.JwtService;
import com.analytics.platform.security.UserDirectory;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserDirectory users;
    private final JwtService jwtService;

    public AuthController(UserDirectory users, JwtService jwtService) {
        this.users = users;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public Mono<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        // BCrypt is CPU-heavy: keep it off the event loop
        return Mono.fromCallable(() -> users.authenticate(request.username(), request.password()))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(Mono::justOrEmpty)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials")))
                .map(u -> new TokenResponse(jwtService.issue(u.username(), u.roles()), "Bearer",
                        jwtService.ttlSeconds(), u.roles()));
    }
}
