package com.vnova.core.filter;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.vnova.observability.logging.LogConstants;

import reactor.core.publisher.Mono;

/**
 * REACTIVE WebFilter to initialize correlation ID at the earliest point in the request lifecycle.
 * 
 * <p>Ensures that:
 * 1. A correlation ID is always available in MDC
 * 2. If the client provides X-Correlation-ID header, use that value
 * 3. Otherwise, generate a new UUID
 * 4. MDC is properly initialized and cleaned up for reactive context
 * </p>
 *
 * <p>This filter is registered as a WebFilter for WebFlux (reactive) applications.
 * It executes BEFORE authentication to ensure correlationId is available throughout the request.
 * Order.HIGHEST_PRECEDENCE ensures it runs first before other filters.</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);
    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // Extract correlation ID from header or generate new UUID
        String rawCorrelationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_ID_HEADER);
        final String correlationId = (rawCorrelationId == null || rawCorrelationId.isBlank())
                ? UUID.randomUUID().toString()
                : rawCorrelationId;

        // Log the incoming request with correlation ID
        log.debug("[CorrelationIdFilter] Assigned correlationId={} | method={} | path={}",
                correlationId, exchange.getRequest().getMethod(), exchange.getRequest().getPath());

        // Proceed with the chain, ensuring MDC is available in the reactive context
        return chain.filter(exchange)
                .contextWrite(reactor.util.context.Context.of(
                    LogConstants.REQUEST_ID, correlationId
                ));
    }
}
