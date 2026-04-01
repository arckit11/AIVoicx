package com.vnova.core.authorization;

import com.vnova.core.bootstrap.properties.SecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * Utility for generating, parsing, and validating JWT tokens.
 *
 * <p>Token payload claims:</p>
 * <ul>
 *   <li>{@code user_id}   — UUID of the authenticated user</li>
 *   <li>{@code tenant_id} — UUID of the tenant the user belongs to</li>
 *   <li>{@code email}     — user's email address</li>
 *   <li>{@code roles}     — list of granted roles (USER, ADMIN, etc.)</li>
 *   <li>{@code iat}       — issued-at timestamp</li>
 *   <li>{@code exp}       — expiration timestamp</li>
 * </ul>
 */
@Component
public class JwtUtility {

    private static final Logger log = LoggerFactory.getLogger(JwtUtility.class);

    private final SecretKey key;
    private final long tokenExpirationSeconds;

    public JwtUtility(SecurityProperties securityProperties) {
        this.key = Keys.hmacShaKeyFor(securityProperties.getJwtSecret().getBytes(StandardCharsets.UTF_8));
        this.tokenExpirationSeconds = securityProperties.getTokenExpirationSeconds();
    }

    // ── Token Generation ────────────────────────────────────────────

    /**
     * Generates a signed JWT token with the given identity claims.
     *
     * @param userId   user identifier
     * @param tenantId tenant identifier
     * @param email    user's email
     * @param roles    granted roles
     * @return a signed JWT string
     */
    public String generateToken(String userId, String tenantId, String email, List<String> roles) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(tokenExpirationSeconds);

        return Jwts.builder()
                .claim("user_id", userId)
                .claim("tenant_id", tenantId)
                .claim("email", email)
                .claim("roles", roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(key)
                .compact();
    }

    /**
     * Returns the configured token expiration in seconds.
     */
    public long getTokenExpirationSeconds() {
        return tokenExpirationSeconds;
    }

    // ── Token Parsing ───────────────────────────────────────────────

    /**
     * Parses the JWT and returns the claims if valid.
     *
     * @throws io.jsonwebtoken.JwtException if token is invalid or expired
     */
    public Claims getAllClaimsFromToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // ── Claim Extraction ────────────────────────────────────────────

    /**
     * Extracts the user_id claim from the token.
     */
    public String getUserIdFromToken(String token) {
        return getAllClaimsFromToken(token).get("user_id", String.class);
    }

    /**
     * Extracts the tenant_id claim from the token.
     */
    public String getTenantIdFromToken(String token) {
        return getAllClaimsFromToken(token).get("tenant_id", String.class);
    }

    /**
     * Extracts the email claim from the token.
     */
    public String getEmailFromToken(String token) {
        return getAllClaimsFromToken(token).get("email", String.class);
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

    // ── Token Validation ────────────────────────────────────────────

    /**
     * Checks whether the token has expired.
     *
     * @return {@code true} if the token is expired
     */
    public boolean isTokenExpired(String token) {
        try {
            Date expiration = getAllClaimsFromToken(token).getExpiration();
            return expiration.before(new Date());
        } catch (ExpiredJwtException e) {
            return true;
        }
    }
}

