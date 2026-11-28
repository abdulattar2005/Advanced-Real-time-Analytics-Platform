package com.analytics.platform.security;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** In-memory user store (demo). Replace with an identity provider / OAuth2 server in production. */
@Service
public class UserDirectory {

    public record StoredUser(String username, String passwordHash, List<String> roles) {}

    private final Map<String, StoredUser> users;
    private final PasswordEncoder encoder;

    public UserDirectory(SecurityProps props, PasswordEncoder encoder) {
        this.encoder = encoder;
        this.users = props.users().stream()
                .map(u -> new StoredUser(u.username(), encoder.encode(u.password()), u.roles()))
                .collect(Collectors.toUnmodifiableMap(StoredUser::username, u -> u));
    }

    public Optional<StoredUser> authenticate(String username, String rawPassword) {
        return Optional.ofNullable(users.get(username))
                .filter(u -> encoder.matches(rawPassword, u.passwordHash()));
    }
}
