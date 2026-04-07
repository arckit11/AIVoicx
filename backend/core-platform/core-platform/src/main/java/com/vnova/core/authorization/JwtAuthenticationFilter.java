package com.vnova.core.authorization;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Servlet filter that intercepts every incoming request to:
 * <ol>
 *   <li>Extract and validate the JWT Bearer token</li>
 *   <li>Parse all claims (user_id, tenant_id, email, roles)</li>
 *   <li>Build a {@link RequestContext} with correlationId and sessionId</li>
 *   <li>Set the Spring Security authentication context</li>
 *   <li>Populate the {@link TenantContextHolder} for downstream access</li>
 *   <li>Log structured context (correlationId, userId, tenantId) via MDC</li>
 * </ol>
 *
 * <p>Public paths (auth, internal, system, actuator) are skipped —
 * they are permitted in {@link com.vnova.core.config.SecurityConfig}.</p>
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String SESSION_ID_HEADER = "X-Session-ID";

    /** Paths that never require a JWT token. */
    private static final Set<String> PUBLIC_PATH_PREFIXES = Set.of(
            "/auth", "/internal", "/api/system", "/actuator"
    );

    private final JwtUtility jwtUtility;

    public JwtAuthenticationFilter(JwtUtility jwtUtility) {
        this.jwtUtility = jwtUtility;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        // Skip authentication for public endpoints
        if (isPublicPath(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Read or generate correlationId
        String rawCorrelationId = request.getHeader(CORRELATION_ID_HEADER);
        final String correlationId = (rawCorrelationId == null || rawCorrelationId.isBlank())
                ? UUID.randomUUID().toString()
                : rawCorrelationId;

        // Read sessionId from header
        String rawSessionId = request.getHeader(SESSION_ID_HEADER);
        final String sessionId = (rawSessionId == null || rawSessionId.isBlank())
                ? "session-" + UUID.randomUUID().toString().substring(0, 8)
                : rawSessionId;

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            // No token — let Spring Security handle the 401 via the entry point
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = jwtUtility.getAllClaimsFromToken(token);

            String userId = claims.get("user_id", String.class);
            String tenantId = claims.get("tenant_id", String.class);
            String email = claims.get("email", String.class);

            if (tenantId == null || tenantId.isBlank()) {
                log.warn("[correlationId={}] JWT missing tenant_id claim", correlationId);
                sendUnauthorized(response);
                return;
            }

            List<String> roles = jwtUtility.getAuthoritiesFromToken(token);
            if (roles.isEmpty()) {
                log.warn("[correlationId={}] JWT has no roles/authorities", correlationId);
                sendUnauthorized(response);
                return;
            }

            // Build authenticated security context
            List<GrantedAuthority> authorities = roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(userId, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(auth);

            // Set ThreadLocal-based TenantContext for downstream access
            TenantContextHolder.set(new TenantContext(tenantId, sessionId));

            // Store RequestContext as a request attribute for downstream controllers/services
            RequestContext requestContext = new RequestContext(
                    userId, tenantId, roles, sessionId, correlationId);
            request.setAttribute("vnova.request.context", requestContext);

            // Structured MDC logging
            MDC.put("correlationId", correlationId);
            MDC.put("userId", userId);
            MDC.put("tenantId", tenantId);

            log.info("[correlationId={} userId={} tenantId={}] Authenticated request: {} {}",
                    correlationId, userId, tenantId,
                    request.getMethod(), path);

            try {
                filterChain.doFilter(request, response);
            } finally {
                // Clean up ThreadLocal and MDC after request completes
                TenantContextHolder.clear();
                SecurityContextHolder.clearContext();
                MDC.remove("correlationId");
                MDC.remove("userId");
                MDC.remove("tenantId");
            }

        } catch (Exception e) {
            log.warn("[correlationId={}] JWT validation failed: {}", correlationId, e.getMessage());
            sendUnauthorized(response);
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

    private void sendUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write(
                "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"UNAUTHORIZED\",\"message\":\"Invalid or expired authentication token.\"}}"
        );
    }
}
