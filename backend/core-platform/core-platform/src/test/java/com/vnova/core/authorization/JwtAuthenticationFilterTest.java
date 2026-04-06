package com.vnova.core.authorization;

import com.vnova.core.bootstrap.properties.SecurityProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "test-secret-key-for-jwt-auth-minimum-256-bits!!";
    private JwtUtility jwtUtility;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityProperties props = new SecurityProperties();
        props.setJwtSecret(SECRET);
        props.setTokenExpirationSeconds(3600);
        jwtUtility = new JwtUtility(props);
        filter = new JwtAuthenticationFilter(jwtUtility);
    }

    @Test
    void validToken_shouldPassFilterAndSetContext() {
        String token = jwtUtility.generateToken("U123", "T1", "user@example.com", List.of("USER"));

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/v1/conversation/chat")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("X-Correlation-ID", "corr-test-001")
                .header("X-Session-ID", "sess-test-001")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<Boolean> chainCalled = new AtomicReference<>(false);
        WebFilterChain chain = webExchange -> {
            chainCalled.set(true);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertTrue(chainCalled.get(), "Filter chain should have been called");
    }

    @Test
    void missingToken_shouldPassWithoutAuth() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/auth/login")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<Boolean> chainCalled = new AtomicReference<>(false);
        WebFilterChain chain = webExchange -> {
            chainCalled.set(true);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertTrue(chainCalled.get(), "Filter chain should pass through for no-token requests");
    }

    @Test
    void expiredToken_shouldReturn401() {
        // Generate a token that's already expired
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String expiredToken = Jwts.builder()
                .claim("user_id", "U123")
                .claim("tenant_id", "T1")
                .claim("email", "user@example.com")
                .claim("roles", List.of("USER"))
                .issuedAt(Date.from(Instant.now().minusSeconds(7200)))
                .expiration(Date.from(Instant.now().minusSeconds(3600)))
                .signWith(key)
                .compact();

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/v1/conversation/chat")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        WebFilterChain chain = webExchange -> Mono.empty();

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void invalidSignature_shouldReturn401() {
        // Generate token with a different key
        SecurityProperties otherProps = new SecurityProperties();
        otherProps.setJwtSecret("different-secret-key-for-testing-minimum-256-bit!");
        otherProps.setTokenExpirationSeconds(3600);
        JwtUtility otherUtility = new JwtUtility(otherProps);

        String token = otherUtility.generateToken("U123", "T1", "user@example.com", List.of("USER"));

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/v1/conversation/chat")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        WebFilterChain chain = webExchange -> Mono.empty();

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void tokenWithoutTenantId_shouldReturn401() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .claim("user_id", "U123")
                .claim("email", "user@example.com")
                .claim("roles", List.of("USER"))
                // no tenant_id
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(key)
                .compact();

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/v1/orders/ORD-001/status")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        WebFilterChain chain = webExchange -> Mono.empty();

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }
}
