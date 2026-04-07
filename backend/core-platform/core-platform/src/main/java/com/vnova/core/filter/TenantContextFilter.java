package com.vnova.core.filter;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.observability.logging.LogConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Servlet filter to extract, validate, and set {@link TenantContext} for each request.
 *
 * <p><b>Strategy:</b></p>
 * <ul>
 *   <li>If the request carries a JWT Bearer token, the {@code JwtAuthenticationFilter}
 *       will set the tenant context from the token's {@code tenant_id} claim.
 *       This filter becomes a no-op for those requests.</li>
 *   <li>For public/internal endpoints without a Bearer token, the filter falls back
 *       to reading {@code X-Tenant-Id} and {@code X-Session-Id} headers. If those
 *       headers are absent on public endpoints, the filter passes through silently.</li>
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TenantContextFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(TenantContextFilter.class);

    private static final String TENANT_ID_HEADER = "X-Tenant-Id";
    private static final String SESSION_ID_HEADER = "X-Session-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        // If a Bearer token is present, the JwtAuthenticationFilter handles tenant context.
        // Skip header-based tenant extraction to avoid conflicts.
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // No Bearer token — attempt header-based tenant context (for public/internal endpoints)
        String tenantId = extractHeader(request, TENANT_ID_HEADER);
        String sessionId = extractHeader(request, SESSION_ID_HEADER);

        // If neither header is present on a public endpoint, pass through without context
        if (tenantId == null && sessionId == null) {
            filterChain.doFilter(request, response);
            return;
        }

        // If only one header is present, use a sensible default for the other
        if (tenantId == null) {
            tenantId = "anonymous";
        }
        if (sessionId == null) {
            sessionId = "anonymous-session";
        }

        TenantContext tenantContext = new TenantContext(tenantId, sessionId);
        TenantContextHolder.set(tenantContext);

        // Set MDC for structured logging
        MDC.put(LogConstants.TENANT_ID, tenantContext.getTenantId());
        MDC.put(LogConstants.SESSION_ID, tenantContext.getSessionId());

        LOGGER.debug("Tenant context initialized for tenantId={} sessionId={}",
                tenantContext.getTenantId(), tenantContext.getSessionId());

        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContextHolder.clear();
            MDC.remove(LogConstants.TENANT_ID);
            MDC.remove(LogConstants.SESSION_ID);
        }
    }

    private String extractHeader(HttpServletRequest request, String headerName) {
        String value = request.getHeader(headerName);
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
