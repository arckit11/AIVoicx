package com.vnova.core.config;

import com.vnova.security.ContextHolder;
import com.vnova.security.TenantContext;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Intercepts requests to extract and set tenant context from headers.
 */
@Component
public class TenantInterceptor implements WebFilter {

    private static final String TENANT_HEADER = "X-Tenant-Id";

    @Override
    @org.springframework.lang.NonNull
    public Mono<Void> filter(@org.springframework.lang.NonNull ServerWebExchange exchange,
            @org.springframework.lang.NonNull WebFilterChain chain) {
        String tenantId = exchange.getRequest().getHeaders().getFirst(TENANT_HEADER);
        if (tenantId != null && !tenantId.isBlank()) {
            ContextHolder.setTenantContext(new TenantContext(tenantId, null, null));
        }
        return chain.filter(exchange)
                .doFinally(signal -> ContextHolder.clear());
    }
}
