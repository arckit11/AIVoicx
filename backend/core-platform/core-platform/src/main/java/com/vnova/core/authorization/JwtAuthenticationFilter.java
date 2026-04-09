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
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Servlet filter that authenticates JWT Bearer tokens for servlet requests.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String SESSION_ID_HEADER = "X-Session-ID";
    private static final Set<String> PUBLIC_PATH_PREFIXES = Set.of(
            "/auth", "/internal", "/api/system", "/actuator"
    );

    private final JwtUtility jwtUtility;

    public JwtAuthenticationFilter(JwtUtility jwtUtility) {
        this.jwtUtility = jwtUtility;
    }

    @Override
    protected boolean shouldNotFilterAsyncDispatch() {
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        if (isPublicPath(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String rawCorrelationId = request.getHeader(CORRELATION_ID_HEADER);
        final String correlationId = (rawCorrelationId == null || rawCorrelationId.isBlank())
                ? UUID.randomUUID().toString()
                : rawCorrelationId;

        String rawSessionId = request.getHeader(SESSION_ID_HEADER);
        final String sessionId = (rawSessionId == null || rawSessionId.isBlank())
                ? "session-" + UUID.randomUUID().toString().substring(0, 8)
                : rawSessionId;

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = jwtUtility.getAllClaimsFromToken(token);

            String userId = claims.get("user_id", String.class);
            String tenantId = claims.get("tenant_id", String.class);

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

            List<GrantedAuthority> authorities = roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();

            RequestContext requestContext = new RequestContext(userId, tenantId, roles, sessionId, correlationId);
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(userId, null, authorities);
            auth.setDetails(requestContext);
            SecurityContextHolder.getContext().setAuthentication(auth);

            TenantContextHolder.set(new TenantContext(tenantId, sessionId));
            request.setAttribute("vnova.request.context", requestContext);

            MDC.put("correlationId", correlationId);
            MDC.put("userId", userId);
            MDC.put("tenantId", tenantId);

            try {
                filterChain.doFilter(request, response);
            } finally {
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
        writeJsonError(response,
                HttpServletResponse.SC_UNAUTHORIZED,
                "UNAUTHORIZED",
                "Invalid or expired authentication token.");
    }

    public static void writeJsonError(HttpServletResponse response,
                                      int status,
                                      String errorCode,
                                      String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json");
        response.getWriter().write(
                "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"" + errorCode
                        + "\",\"message\":\"" + message + "\"}}");
    }
}
