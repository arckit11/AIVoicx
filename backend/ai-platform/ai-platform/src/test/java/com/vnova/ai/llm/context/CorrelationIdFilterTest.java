package com.vnova.ai.llm.context;

import com.vnova.ai.llm.support.RequestContextHolder;
import com.vnova.ai.llm.support.ReactiveRequestContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    @AfterEach
    void cleanup() {
        RequestContextHolder.clear();
        MDC.clear();
    }

    @Test
    void inboundCorrelationIdIsReused() {
        CorrelationIdFilter filter = new CorrelationIdFilter(() -> "generated");

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/internal/llm-usage/summary")
                        .header("X-Correlation-Id", "corr-header")
                        .header("X-Tenant-Id", "tenant-1")
                        .header("X-Session-Id", "session-1")
                        .header("X-Request-Id", "request-1")
                        .build());
        AtomicReference<String> seenInChain = new AtomicReference<>();
        AtomicReference<String> seenInReactorContext = new AtomicReference<>();

        Mono<Void> result = filter.filter(exchange, webExchange -> {
            seenInChain.set(MDC.get(MdcContextUtil.CORRELATION_ID));
            assertThat(RequestContextHolder.get().correlationId()).isEqualTo("corr-header");
            assertThat(ReactiveRequestContext.fromExchange(webExchange).correlationId()).isEqualTo("corr-header");
            return Mono.deferContextual(contextView -> {
                seenInReactorContext.set(ReactiveRequestContext.fromContextView(contextView).correlationId());
                return Mono.empty();
            });
        });

        StepVerifier.create(result).verifyComplete();

        assertThat(seenInChain.get()).isEqualTo("corr-header");
        assertThat(seenInReactorContext.get()).isEqualTo("corr-header");
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Correlation-Id")).isEqualTo("corr-header");
        assertThat(RequestContextHolder.get()).isNull();
        assertThat(MDC.get(MdcContextUtil.CORRELATION_ID)).isNull();
    }

    @Test
    void missingCorrelationIdGeneratesNewValue() {
        CorrelationIdFilter filter = new CorrelationIdFilter(() -> "generated-correlation");

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/internal/llm-usage/summary").build());
        Mono<Void> result = filter.filter(exchange, webExchange -> {
            assertThat(MDC.get(MdcContextUtil.CORRELATION_ID)).isEqualTo("generated-correlation");
            return Mono.empty();
        });

        StepVerifier.create(result).verifyComplete();

        assertThat(exchange.getResponse().getHeaders().getFirst("X-Correlation-Id"))
                .isEqualTo("generated-correlation");
    }
}
