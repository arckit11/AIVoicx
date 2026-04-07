package com.vnova.core.authorization;

import com.vnova.core.bootstrap.properties.SecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilityTest {

    private JwtUtility jwtUtility;
    private static final String SECRET = "test-secret-key-for-jwt-auth-minimum-256-bits!!";

    @BeforeEach
    void setUp() {
        SecurityProperties props = new SecurityProperties();
        props.setJwtSecret(SECRET);
        props.setTokenExpirationSeconds(3600);
        jwtUtility = new JwtUtility(props);
    }

    @Test
    void generateToken_shouldProduceValidJwt() {
        String token = jwtUtility.generateToken("U123", "T1", "user@example.com", List.of("USER"));

        assertNotNull(token);
        assertFalse(token.isBlank());
        // JWT has 3 dot-separated parts
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void extractClaims_shouldReturnAllFields() {
        String token = jwtUtility.generateToken("U456", "T2", "admin@example.com", List.of("ADMIN", "USER"));

        Claims claims = jwtUtility.getAllClaimsFromToken(token);

        assertEquals("U456", claims.get("user_id", String.class));
        assertEquals("T2", claims.get("tenant_id", String.class));
        assertEquals("admin@example.com", claims.get("email", String.class));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }

    @Test
    void getUserIdFromToken_shouldReturnUserId() {
        String token = jwtUtility.generateToken("U789", "T3", "test@example.com", List.of("USER"));

        assertEquals("U789", jwtUtility.getUserIdFromToken(token));
    }

    @Test
    void getTenantIdFromToken_shouldReturnTenantId() {
        String token = jwtUtility.generateToken("U100", "T50", "test@example.com", List.of("USER"));

        assertEquals("T50", jwtUtility.getTenantIdFromToken(token));
    }

    @Test
    void getEmailFromToken_shouldReturnEmail() {
        String token = jwtUtility.generateToken("U100", "T50", "hello@vnova.com", List.of("USER"));

        assertEquals("hello@vnova.com", jwtUtility.getEmailFromToken(token));
    }

    @Test
    void getAuthoritiesFromToken_shouldReturnRoles() {
        String token = jwtUtility.generateToken("U100", "T50", "test@example.com", List.of("USER", "ADMIN"));

        List<String> roles = jwtUtility.getAuthoritiesFromToken(token);

        assertEquals(2, roles.size());
        assertTrue(roles.contains("USER"));
        assertTrue(roles.contains("ADMIN"));
    }

    @Test
    void isTokenExpired_shouldReturnFalseForValidToken() {
        String token = jwtUtility.generateToken("U100", "T50", "test@example.com", List.of("USER"));

        assertFalse(jwtUtility.isTokenExpired(token));
    }

    @Test
    void isTokenExpired_shouldReturnTrueForExpiredToken() {
        // Create a utility with 0-second expiration
        SecurityProperties props = new SecurityProperties();
        props.setJwtSecret(SECRET);
        props.setTokenExpirationSeconds(0);
        JwtUtility expiredUtility = new JwtUtility(props);

        String token = expiredUtility.generateToken("U100", "T50", "test@example.com", List.of("USER"));

        assertTrue(expiredUtility.isTokenExpired(token));
    }

    @Test
    void invalidSignature_shouldThrowException() {
        String token = jwtUtility.generateToken("U100", "T50", "test@example.com", List.of("USER"));

        // Create a different utility with a different secret
        SecurityProperties otherProps = new SecurityProperties();
        otherProps.setJwtSecret("different-secret-key-for-testing-minimum-256-bit!");
        otherProps.setTokenExpirationSeconds(3600);
        JwtUtility otherUtility = new JwtUtility(otherProps);

        assertThrows(Exception.class, () -> otherUtility.getAllClaimsFromToken(token));
    }
}
