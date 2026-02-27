package com.vnova.core.filter;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.exception.MissingTenantContextException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Servlet Filter to extract, validate, and set {@link TenantContext} for each request.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TenantContextFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(TenantContextFilter.class);

    private static final String TENANT_ID_HEADER = "X-Tenant-Id";
    private static final String SESSION_ID_HEADER = "X-Session-Id";

    private static final String MDC_TENANT_ID_KEY = "tenantId";
    private static final String MDC_SESSION_ID_KEY = "sessionId";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String tenantId = extractHeader(request, TENANT_ID_HEADER);
        String sessionId = extractHeader(request, SESSION_ID_HEADER);

        TenantContext tenantContext = new TenantContext(tenantId, sessionId);
        try {
            TenantContextHolder.set(tenantContext);

            MDC.put(MDC_TENANT_ID_KEY, tenantContext.getTenantId());
            MDC.put(MDC_SESSION_ID_KEY, tenantContext.getSessionId());

            LOGGER.debug("Tenant context initialized for tenantId={} sessionId={}",
                    tenantContext.getTenantId(), tenantContext.getSessionId());

            filterChain.doFilter(request, response);
        } finally {
            TenantContextHolder.clear();
            MDC.remove(MDC_TENANT_ID_KEY);
            MDC.remove(MDC_SESSION_ID_KEY);
        }
    }

    private String extractHeader(HttpServletRequest request, String headerName) {
        String value = request.getHeader(headerName);
        if (value == null || value.trim().isEmpty()) {
            throw new MissingTenantContextException("Tenant context is required");
        }
        return value.trim();
    }
}
