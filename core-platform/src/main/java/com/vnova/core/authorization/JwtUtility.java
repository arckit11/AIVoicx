package com.vnova.core.authorization;

import com.vnova.core.bootstrap.properties.SecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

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
}
