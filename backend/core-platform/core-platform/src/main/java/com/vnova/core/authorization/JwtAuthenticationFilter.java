package com.vnova.core.authorization;

import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * WebFilter that intercepts every incoming request to:
 * <ol>
 *   <li>Extract and validate the JWT Bearer token</li>
 *   <li>Parse all claims (user_id, tenant_id, email, roles)</li>
 *   <li>Build a {@link RequestContext} with correlationId and sessionId</li>
 *   <li>Set the Spring Security authentication context</li>
 *   <li>Attach the RequestContext to Reactor's context for downstream use</li>
 *   <li>Log structured context (correlationId, userId, tenantId)</li>
 * </ol>
 */
@Component
public class JwtAuthenticationFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String SESSION_ID_HEADER = "X-Session-ID";

    private final JwtUtility jwtUtility;

    public JwtAuthenticationFilter(JwtUtility jwtUtility) {
        this.jwtUtility = jwtUtility;
    }

    @Override
    @org.springframework.lang.NonNull
    public Mono<Void> filter(@org.springframework.lang.NonNull ServerWebExchange exchange,
            @org.springframework.lang.NonNull WebFilterChain chain) {

        // Read or generate correlationId
        String correlationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        // Read sessionId from header
        String sessionId = exchange.getRequest().getHeaders().getFirst(SESSION_ID_HEADER);
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = "session-" + UUID.randomUUID().toString().substring(0, 8);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            // No token — pass through (security config will enforce authentication on protected routes)
            return chain.filter(exchange);
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = jwtUtility.getAllClaimsFromToken(token);

            String userId = claims.get("user_id", String.class);
            String tenantId = claims.get("tenant_id", String.class);
            String email = claims.get("email", String.class);

            if (tenantId == null || tenantId.isBlank()) {
                log.warn("[correlationId={}] JWT missing tenant_id claim", correlationId);
                return unauthorized(exchange);
            }

            List<String> roles = jwtUtility.getAuthoritiesFromToken(token);
            if (roles.isEmpty()) {
                log.warn("[correlationId={}] JWT has no roles/authorities", correlationId);
                return unauthorized(exchange);
            }

            // Build authenticated security context
            List<GrantedAuthority> authorities = roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(role))
                    .toList();

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(userId, null, authorities);

            // Build RequestContext
            RequestContext requestContext = new RequestContext(
                    userId, tenantId, roles, sessionId, correlationId);

            // Structured logging
            log.info("[correlationId={} userId={} tenantId={}] Authenticated request: {} {}",
                    correlationId, userId, tenantId,
                    exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath().value());

            return chain.filter(exchange)
                    .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                    .contextWrite(ReactiveRequestContext.set(requestContext));

        } catch (Exception e) {
            log.warn("[correlationId={}] JWT validation failed: {}", correlationId, e.getMessage());
            return unauthorized(exchange);
        }
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }
}

