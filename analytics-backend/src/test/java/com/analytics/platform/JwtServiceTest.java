package com.analytics.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.analytics.platform.security.JwtService;
import com.analytics.platform.security.SecurityProps;
import io.jsonwebtoken.JwtException;
import java.util.List;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-which-is-definitely-32-chars-long";

    private JwtService service(String secret) {
        return new JwtService(new SecurityProps(secret, 5, List.of(), 100, List.of()));
    }

    @Test
    void issuedTokenCanBeParsed() {
        JwtService jwt = service(SECRET);
        String token = jwt.issue("analyst", List.of("ANALYST"));
        var claims = jwt.parse(token);
        assertEquals("analyst", claims.getSubject());
        assertEquals(List.of("ANALYST"), claims.get("roles", List.class));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = service("another-secret-that-is-also-at-least-32-characters").issue("x", List.of());
        assertThrows(JwtException.class, () -> service(SECRET).parse(token));
    }
}
