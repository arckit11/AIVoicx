package com.vnova.ai.llm.context;

import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;
import com.vnova.ai.llm.support.ReactiveRequestContext;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Map;

@Component
public class CorrelationIdFilter implements WebFilter {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    private final CorrelationIdGenerator correlationIdGenerator;

    public CorrelationIdFilter(CorrelationIdGenerator correlationIdGenerator) {
        this.correlationIdGenerator = correlationIdGenerator;
    }

    @Override
    public @NonNull Mono<Void> filter(@NonNull ServerWebExchange exchange, @NonNull WebFilterChain chain) {
        RequestContext previousContext = RequestContextHolder.get();
        Map<String, String> previousMdc = MdcContextUtil.snapshot();

        String correlationId = headerOrNull(exchange, CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = correlationIdGenerator.generate();
        }

        RequestContext currentContext = new RequestContext(
                headerOrNull(exchange, "X-Tenant-Id"),
                headerOrNull(exchange, "X-Session-Id"),
                headerOrNull(exchange, "X-Request-Id"),
                exchange.getRequest().getURI().getPath(),
                null,
                correlationId);

        ReactiveRequestContext.attach(exchange, currentContext);
        exchange.getResponse().getHeaders().set(CORRELATION_ID_HEADER, correlationId);

        return Mono.defer(() -> {
            RequestContextHolder.set(currentContext);
            MdcContextUtil.putRequestContext(currentContext);
            return chain.filter(exchange);
        }).contextWrite(ReactiveRequestContext.write(currentContext)).doFinally(signalType -> {
            if (previousContext == null) {
                RequestContextHolder.clear();
            } else {
                RequestContextHolder.set(previousContext);
            }
            MdcContextUtil.restore(previousMdc);
        });
    }

    private String headerOrNull(ServerWebExchange exchange, String headerName) {
        String value = exchange.getRequest().getHeaders().getFirst(headerName);
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}
