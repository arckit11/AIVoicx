package com.vnova.core.filter;

import com.vnova.core.context.TenantContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TenantContextFilterTest {

    private TenantContextFilter filter;
    private WebFilterChain filterChain;

    @BeforeEach
    void setUp() {
        filter = new TenantContextFilter();
        filterChain = mock(WebFilterChain.class);
        when(filterChain.filter(any())).thenReturn(Mono.empty());
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
        MDC.clear();
    }

    @Test
    void shouldExtractContextAndProceed() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/memory")
                .header("tenant_id", "tenantX")
                .header("session_id", "sessionY")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(filter.filter(exchange, filterChain)).verifyComplete();

        verify(filterChain, times(1)).filter(exchange);
        // Assert cleared after chain
        assertThrows(RuntimeException.class, TenantContextHolder::getContext);
    }

    @Test
    void shouldRejectRequestWithMissingTenantId() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/memory")
                .header("session_id", "sessionY")
                .build(); // No tenant_id
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(filter.filter(exchange, filterChain)).verifyComplete();

        assertEquals(HttpStatus.BAD_REQUEST, exchange.getResponse().getStatusCode());
        verify(filterChain, never()).filter(any());
    }
}
