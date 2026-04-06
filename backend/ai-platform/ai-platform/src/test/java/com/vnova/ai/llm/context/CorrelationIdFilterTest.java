package com.vnova.ai.llm.context;

import com.vnova.ai.llm.support.RequestContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    @AfterEach
    void cleanup() {
        RequestContextHolder.clear();
        MDC.clear();
    }

    @Test
    void inboundCorrelationIdIsReused() throws ServletException, IOException {
        CorrelationIdFilter filter = new CorrelationIdFilter(() -> "generated");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/internal/llm-usage/summary");
        request.addHeader("X-Correlation-Id", "corr-header");
        request.addHeader("X-Tenant-Id", "tenant-1");
        request.addHeader("X-Session-Id", "session-1");
        request.addHeader("X-Request-Id", "request-1");

        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> seenInChain = new AtomicReference<>();

        FilterChain chain = (req, res) -> {
            seenInChain.set(MDC.get(MdcContextUtil.CORRELATION_ID));
            assertThat(RequestContextHolder.get().correlationId()).isEqualTo("corr-header");
        };

        filter.doFilter(request, response, chain);

        assertThat(seenInChain.get()).isEqualTo("corr-header");
        assertThat(response.getHeader("X-Correlation-Id")).isEqualTo("corr-header");
        assertThat(RequestContextHolder.get()).isNull();
        assertThat(MDC.get(MdcContextUtil.CORRELATION_ID)).isNull();
    }

    @Test
    void missingCorrelationIdGeneratesNewValue() throws ServletException, IOException {
        CorrelationIdFilter filter = new CorrelationIdFilter(() -> "generated-correlation");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/internal/llm-usage/summary");

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            assertThat(MDC.get(MdcContextUtil.CORRELATION_ID)).isEqualTo("generated-correlation");
        };

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("X-Correlation-Id")).isEqualTo("generated-correlation");
    }
}
