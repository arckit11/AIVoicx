package com.vnova.core.authorization;

import com.vnova.core.bootstrap.properties.SecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Utility for parsing and validating JWT tokens.
 */
@Component
public class JwtUtility {

    private final SecretKey key;

    public JwtUtility(SecurityProperties securityProperties) {
        this.key = Keys.hmacShaKeyFor(securityProperties.getJwtSecret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Parses the JWT and returns the claims if valid.
     */
    public Claims getAllClaimsFromToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Extracts the tenant_id claim from the token.
     */
    public String getTenantIdFromToken(String token) {
        return getAllClaimsFromToken(token).get("tenant_id", String.class);
    }

    /**
     * Extracts authorities from token claims.
     * Supports either "authorities" or "roles" claim with list or comma-separated formats.
     */
    public List<String> getAuthoritiesFromToken(String token) {
        Claims claims = getAllClaimsFromToken(token);
        Object raw = claims.get("authorities");
        if (raw == null) {
            raw = claims.get("roles");
        }
        if (raw == null) {
            return List.of();
        }
        if (raw instanceof String value) {
            return List.of(value.split(",")).stream()
                    .map(String::trim)
                    .filter(entry -> !entry.isBlank())
                    .toList();
        }
        if (raw instanceof Collection<?> values) {
            return values.stream()
                    .filter(Objects::nonNull)
                    .map(Object::toString)
                    .map(String::trim)
                    .filter(entry -> !entry.isBlank())
                    .toList();
        }
        return List.of(raw.toString().trim()).stream()
                .filter(entry -> !entry.isBlank())
                .toList();
    }
}
