package com.vnova.core.authorization;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Reactive WebFilter that authenticates JWT Bearer tokens for WebFlux requests.
 */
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
            "/v1/plugins",
            "/v1/voice"
    );

    private final JwtUtility jwtUtility;

    public JwtAuthenticationFilter(JwtUtility jwtUtility) {
        this.jwtUtility = jwtUtility;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        
        // Skip filtering for OPTIONS (CORS preflight) and public paths
        if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS || isPublicPath(path)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return chain.filter(exchange);
        }

        String token = authHeader.substring(7);
        String correlationId = headerOrDefault(
                exchange.getRequest().getHeaders().getFirst(CORRELATION_ID_HEADER),
                UUID.randomUUID().toString());
        String sessionId = headerOrDefault(
                exchange.getRequest().getHeaders().getFirst(SESSION_ID_HEADER),
                "session-" + UUID.randomUUID().toString().substring(0, 8));

        try {
            Claims claims = jwtUtility.getAllClaimsFromToken(token);
            String userId = claims.get("user_id", String.class);
            String tenantId = claims.get("tenant_id", String.class);
            List<String> roles = jwtUtility.getAuthoritiesFromToken(token);

            if (tenantId == null || tenantId.isBlank() || roles.isEmpty()) {
                log.warn("[correlationId={}] JWT missing tenant_id or roles", correlationId);
                return writeJsonError(exchange.getResponse(), 401, "UNAUTHORIZED",
                        "Invalid or expired authentication token.");
            }

            List<GrantedAuthority> authorities = roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userId, null, authorities);
            
            RequestContext requestContext = new RequestContext(
                    userId, tenantId, roles, sessionId, correlationId);
            
            SecurityContextImpl securityContext = new SecurityContextImpl(authentication);

            return Mono.defer(() -> {
                        // Put context into ThreadLocal for any non-reactive code (MDC, fallback context)
                        TenantContextHolder.set(new TenantContext(tenantId, sessionId));
                        MDC.put("correlationId", correlationId);
                        MDC.put("userId", userId);
                        MDC.put("tenantId", tenantId);
                        
                        return chain.filter(exchange)
                                .contextWrite(ReactiveRequestContext.set(requestContext))
                                .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(securityContext)));
                    })
                    .doFinally(signalType -> {
                        TenantContextHolder.clear();
                        MDC.remove("correlationId");
                        MDC.remove("userId");
                        MDC.remove("tenantId");
                    });
        } catch (Exception ex) {
            log.warn("[correlationId={}] JWT validation failed: {}", correlationId, ex.getMessage());
            return writeJsonError(exchange.getResponse(), 401, "UNAUTHORIZED",
                    "Invalid or expired authentication token.");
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

    private String headerOrDefault(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value;
    }

    public static Mono<Void> writeJsonError(ServerHttpResponse response,
                                            int status,
                                            String errorCode,
                                            String message) {
        response.setStatusCode(HttpStatus.valueOf(status));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] payload = ("{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"" + errorCode
                + "\",\"message\":\"" + message + "\"}}").getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(payload);
        return response.writeWith(Mono.just(buffer));
    }
}
