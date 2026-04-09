package com.vnova.core.authorization;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import io.jsonwebtoken.Claims;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthenticationFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String SESSION_ID_HEADER = "X-Session-ID";
    private static final Set<String> PUBLIC_PATH_PREFIXES = Set.of(
            "/auth",
            "/api/v1/auth",
            "/health",
            "/internal",
            "/api/system",
            "/actuator",
            "/api/v1/products",
            "/api/fake-orders",
            "/v1/sessions",
            "/v1/plugins");

    private final JwtUtility jwtUtility;

    public JwtAuthenticationFilter(JwtUtility jwtUtility) {
        this.jwtUtility = jwtUtility;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        String rawCorrelationId = request.getHeaders().getFirst(CORRELATION_ID_HEADER);
        final String correlationId = (rawCorrelationId == null || rawCorrelationId.isBlank())
                ? UUID.randomUUID().toString()
                : rawCorrelationId;

        String rawSessionId = request.getHeaders().getFirst(SESSION_ID_HEADER);
        final String sessionId = (rawSessionId == null || rawSessionId.isBlank())
                ? "session-" + UUID.randomUUID().toString().substring(0, 8)
                : rawSessionId;

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return chain.filter(exchange);
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = jwtUtility.getAllClaimsFromToken(token);
            String userId = claims.get("user_id", String.class);
            String tenantId = claims.get("tenant_id", String.class);

            if (tenantId == null || tenantId.isBlank()) {
                log.warn("[correlationId={}] JWT missing tenant_id claim", correlationId);
                return chain.filter(exchange);
            }

            List<String> roles = jwtUtility.getAuthoritiesFromToken(token);
            List<GrantedAuthority> authorities = roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();

            RequestContext context = new RequestContext(userId, tenantId, roles, sessionId, correlationId);
            exchange.getAttributes().put("vnova.request.context", context);

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(userId, token, authorities);
            auth.setDetails(context);
            SecurityContext securityContext = new SecurityContextImpl(auth);

            log.info("[correlationId={} userId={} tenantId={}] Authenticated request: {} {}",
                    correlationId, userId, tenantId, request.getMethod(), path);

            return chain.filter(exchange)
                    .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(securityContext)))
                    .contextWrite(ctx -> ctx.put(RequestContext.class, context));
        } catch (Exception e) {
            log.warn("[correlationId={}] JWT validation failed: {}", correlationId, e.getMessage());
            return chain.filter(exchange);
        }
    }

    private boolean isPublicPath(String path) {
        for (String prefix : PUBLIC_PATH_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
