package com.vnova.ai.llm.context;

import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.lang.NonNull;

import java.io.IOException;
import java.util.Map;

@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    private final CorrelationIdGenerator correlationIdGenerator;

    public CorrelationIdFilter(CorrelationIdGenerator correlationIdGenerator) {
        this.correlationIdGenerator = correlationIdGenerator;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        RequestContext previousContext = RequestContextHolder.get();
        Map<String, String> previousMdc = MdcContextUtil.snapshot();

        String correlationId = headerOrNull(request, CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = correlationIdGenerator.generate();
        }

        RequestContext currentContext = new RequestContext(
                headerOrNull(request, "X-Tenant-Id"),
                headerOrNull(request, "X-Session-Id"),
                headerOrNull(request, "X-Request-Id"),
                request.getRequestURI(),
                null,
                correlationId);

        RequestContextHolder.set(currentContext);
        MdcContextUtil.putRequestContext(currentContext);
        response.setHeader(CORRELATION_ID_HEADER, correlationId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            if (previousContext == null) {
                RequestContextHolder.clear();
            } else {
                RequestContextHolder.set(previousContext);
            }
            MdcContextUtil.restore(previousMdc);
        }
    }

    private String headerOrNull(HttpServletRequest request, String headerName) {
        String value = request.getHeader(headerName);
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}
