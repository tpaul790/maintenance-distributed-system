package com.maintenance.utility.security;

import com.maintenance.utility.config.AppProperties;
import com.maintenance.utility.entity.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

@Component
public class JwtValidator {

    private final SecretKey key;

    public JwtValidator(AppProperties props) {
        this.key = Keys.hmacShaKeyFor(props.jwt().secret().getBytes(StandardCharsets.UTF_8));
    }

    /** Returns the authenticated principal if the JWT is valid and contains userId, sub, and role claims. */
    public Optional<AuthenticatedUser> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String email = claims.getSubject();
            String roleStr = claims.get("role", String.class);
            String userIdStr = claims.get("userId", String.class);
            if (email == null || email.isBlank() || roleStr == null || userIdStr == null) {
                return Optional.empty();
            }
            return Optional.of(new AuthenticatedUser(
                    UUID.fromString(userIdStr),
                    email,
                    Role.valueOf(roleStr)
            ));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
