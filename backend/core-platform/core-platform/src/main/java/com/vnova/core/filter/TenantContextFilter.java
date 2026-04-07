package com.vnova.core.filter;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.exception.MissingTenantContextException;
import com.vnova.observability.logging.LogConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Reactive filter to extract, validate, and set {@link TenantContext} for each request.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TenantContextFilter implements WebFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(TenantContextFilter.class);

    private static final String TENANT_ID_HEADER = "X-Tenant-Id";
    private static final String SESSION_ID_HEADER = "X-Session-Id";

    @Override
    @org.springframework.lang.NonNull
    public Mono<Void> filter(@org.springframework.lang.NonNull ServerWebExchange exchange,
            @org.springframework.lang.NonNull WebFilterChain chain) {
        String tenantId = extractHeader(exchange, TENANT_ID_HEADER);
        String sessionId = extractHeader(exchange, SESSION_ID_HEADER);

        TenantContext tenantContext = new TenantContext(tenantId, sessionId);
        TenantContextHolder.set(tenantContext);

        // Set MDC for any synchronous work; for reactive pipelines, MdcContextLifter will
        // continuously lift these values from Reactor Context across thread boundaries.
        MDC.put(LogConstants.TENANT_ID, tenantContext.getTenantId());
        MDC.put(LogConstants.SESSION_ID, tenantContext.getSessionId());

        LOGGER.debug("Tenant context initialized for tenantId={} sessionId={}",
                tenantContext.getTenantId(), tenantContext.getSessionId());

        return chain.filter(exchange)
                .contextWrite(ctx -> ctx
                        .put(LogConstants.TENANT_ID, tenantContext.getTenantId())
                        .put(LogConstants.SESSION_ID, tenantContext.getSessionId()))
                .doFinally(signalType -> {
                    TenantContextHolder.clear();
                    MDC.remove(LogConstants.TENANT_ID);
                    MDC.remove(LogConstants.SESSION_ID);
                });
    }

    private String extractHeader(ServerWebExchange exchange, String headerName) {
        String value = exchange.getRequest().getHeaders().getFirst(headerName);
        if (value == null || value.trim().isEmpty()) {
            throw new MissingTenantContextException("Tenant context is required");
        }
        return value.trim();
    }
}
