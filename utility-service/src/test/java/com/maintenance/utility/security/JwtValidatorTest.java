package com.maintenance.utility.security;

import com.maintenance.utility.config.AppProperties;
import com.maintenance.utility.entity.Role;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtValidatorTest {

    private static final String SECRET = "change-me-please-use-a-long-random-secret-at-least-32-chars";

    private final JwtValidator validator = new JwtValidator(
            new AppProperties(new AppProperties.Jwt(SECRET, "jwt_token")));

    @Test
    void parseExtractsAuthenticatedUserFromValidToken() {
        UUID userId = UUID.randomUUID();
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        Instant now = Instant.now();
        String token = Jwts.builder()
                .subject("locatar@asociatie.ro")
                .claim("role", "TENANT")
                .claim("userId", userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(key)
                .compact();

        Optional<AuthenticatedUser> parsed = validator.parse(token);

        assertThat(parsed).contains(new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT));
    }

    @Test
    void parseRejectsInvalidSignatureAndExpiredToken() {
        SecretKey wrongKey = Keys.hmacShaKeyFor(
                "another-completely-different-secret-at-least-32-chars".getBytes(StandardCharsets.UTF_8));
        Instant past = Instant.now().minusSeconds(60);
        String badSig = Jwts.builder()
                .subject("locatar@asociatie.ro")
                .claim("role", "TENANT")
                .claim("userId", UUID.randomUUID().toString())
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(wrongKey)
                .compact();

        SecretKey validKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String expired = Jwts.builder()
                .subject("locatar@asociatie.ro")
                .claim("role", "TENANT")
                .claim("userId", UUID.randomUUID().toString())
                .expiration(Date.from(past))
                .signWith(validKey)
                .compact();

        assertThat(validator.parse(badSig)).isEmpty();
        assertThat(validator.parse(expired)).isEmpty();
        assertThat(validator.parse("not-a-jwt")).isEmpty();
    }
}
