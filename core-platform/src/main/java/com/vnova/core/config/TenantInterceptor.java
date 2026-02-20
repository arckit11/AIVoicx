package com.vnova.core.config;

import com.vnova.security.ContextHolder;
import com.vnova.security.TenantContext;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Reactive WebFilter that extracts tenant context from request headers.
 */
@Component
public class TenantInterceptor implements WebFilter {

    private static final String TENANT_HEADER = "X-Tenant-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String tenantId = exchange.getRequest().getHeaders().getFirst(TENANT_HEADER);
        if (tenantId != null && !tenantId.isBlank()) {
            ContextHolder.setTenantContext(new TenantContext(tenantId, null, null));
        }
        return chain.filter(exchange)
                .doFinally(signal -> ContextHolder.clear());
    }
}
