package com.vnova.core.bootstrap;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * A reactive WebFilter that gates traffic based on system readiness.
 * If the {@link CoreStartupOrchestrator} indicates the system is not ready,
 * this filter returns a 503 Service Unavailable response.
 *
 * <p>
 * This prevents the "Timing Gap" where Netty starts during context refresh
 * but before ApplicationRunner (startup orchestrator) completes module
 * initialization.
 * </p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ReadinessGatedFilter implements WebFilter {

    private final CoreStartupOrchestrator startupOrchestrator;

    public ReadinessGatedFilter(CoreStartupOrchestrator startupOrchestrator) {
        this.startupOrchestrator = startupOrchestrator;
    }

    @Override
    @org.springframework.lang.NonNull
    public Mono<Void> filter(@org.springframework.lang.NonNull ServerWebExchange exchange,
            @org.springframework.lang.NonNull WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // Bypass readiness check for actuator health endpoints
        if (path.startsWith("/actuator/health") || path.startsWith("/health")) {
            return chain.filter(exchange);
        }

        if (!startupOrchestrator.isSystemReady()) {
            exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
            return exchange.getResponse().setComplete();
        }

        return chain.filter(exchange);
    }
}
