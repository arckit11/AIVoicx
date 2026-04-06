package com.voixnova.core.middleware;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Servlet filter that extracts or generates a correlation ID for every request.
 *
 * <p>Behaviour:
 * <ol>
 *   <li>Reads the {@code X-Correlation-ID} header from the incoming request.</li>
 *   <li>If the header is absent or blank, generates a new UUID.</li>
 *   <li>Stores the ID in {@link CorrelationIdHolder} (thread-local) and in
 *       SLF4J {@link MDC} under the key {@code correlationId}.</li>
 *   <li>Adds the ID to the response header so clients can correlate responses.</li>
 *   <li>Cleans up thread-local and MDC after the request completes.</li>
 * </ol>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter implements Filter {

    public static final String HEADER_NAME = "X-Correlation-ID";
    public static final String MDC_KEY = "correlationId";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        try {
            String correlationId = extractOrGenerate(request);

            // Store in thread-local context
            CorrelationIdHolder.set(correlationId);

            // Store in SLF4J MDC so loggers can include it via %X{correlationId}
            MDC.put(MDC_KEY, correlationId);

            // Echo the correlation ID back in the response header
            if (response instanceof HttpServletResponse httpResponse) {
                httpResponse.setHeader(HEADER_NAME, correlationId);
            }

            chain.doFilter(request, response);
        } finally {
            CorrelationIdHolder.clear();
            MDC.remove(MDC_KEY);
        }
    }

    private String extractOrGenerate(ServletRequest request) {
        if (request instanceof HttpServletRequest httpRequest) {
            String header = httpRequest.getHeader(HEADER_NAME);
            if (header != null && !header.isBlank()) {
                return header.trim();
            }
        }
        return UUID.randomUUID().toString();
    }
}
