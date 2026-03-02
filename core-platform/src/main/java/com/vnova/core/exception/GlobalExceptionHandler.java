package com.vnova.core.exception;

import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.SessionExpiredEvent;
import com.vnova.core.events.TenantAccessViolationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;

import java.time.Instant;
import java.util.Map;

/**
 * Global exception handler for the core-platform REST API.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

        private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
        private static final String CORRELATION_HEADER = "X-Correlation-Id";

        private static final String TENANT_CONTEXT_ERROR_CODE = "TENANT_CONTEXT_MISSING";
        private static final String TENANT_CONTEXT_ERROR_MESSAGE = "Tenant context is required";
        private static final String TENANT_ACCESS_ERROR_MESSAGE = "Access denied";

        private final EventPublisher eventPublisher;

        public GlobalExceptionHandler(EventPublisher eventPublisher) {
                this.eventPublisher = eventPublisher;
        }

        @ExceptionHandler(MissingTenantContextException.class)
        public ResponseEntity<ApiError> handleMissingTenantContext(
                        MissingTenantContextException ex) {
                ApiError body = new ApiError(TENANT_CONTEXT_ERROR_CODE, TENANT_CONTEXT_ERROR_MESSAGE);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiError> handleIllegalArgument(
                        IllegalArgumentException ex) {
                ApiError body = new ApiError(TENANT_CONTEXT_ERROR_CODE, TENANT_CONTEXT_ERROR_MESSAGE);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
        }

        @ExceptionHandler(SessionExpiredException.class)
        public ResponseEntity<Map<String, Object>> handleSessionExpired(
                        SessionExpiredException ex, ServerWebExchange exchange) {

                log.info("Session expired: {}", ex.getMessage());

                // Extract correlation ID from request headers when available
                String correlationId = exchange.getRequest().getHeaders()
                                .getFirst(CORRELATION_HEADER);

                // Emit structured event (non-blocking via @Async publisher)
                eventPublisher.publish(new SessionExpiredEvent(
                                ex.getSessionId(),
                                ex.getTenantId(),
                                correlationId));

                return ResponseEntity.status(ex.getStatus()).body(Map.of(
                                "error", ex.getErrorCode(),
                                "message", ex.getMessage(),
                                "timestamp", Instant.now().toString()));
        }

        @ExceptionHandler(TenantAccessViolationException.class)
        public ResponseEntity<Map<String, Object>> handleTenantAccessViolation(
                        TenantAccessViolationException ex, ServerWebExchange exchange) {

                log.warn("Tenant access violation detected: {}", ex.getMessage());

                String correlationId = exchange.getRequest().getHeaders()
                                .getFirst(CORRELATION_HEADER);

                eventPublisher.publish(new TenantAccessViolationEvent(
                                ex.getSessionId(),
                                ex.getRequestTenantId(),
                                ex.getResourceTenantId(),
                                ex.getRequestTenantId(),
                                correlationId));

                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                                "error", ErrorCodes.TENANT_ACCESS_DENIED,
                                "message", TENANT_ACCESS_ERROR_MESSAGE,
                                "timestamp", Instant.now().toString()));
        }

        @ExceptionHandler(TenantAccessDeniedException.class)
        public ResponseEntity<Map<String, Object>> handleTenantAccessDenied(
                        TenantAccessDeniedException ex, ServerWebExchange exchange) {
                log.warn("Tenant access denied detected: {}", ex.getMessage());

                String correlationId = exchange.getRequest().getHeaders()
                                .getFirst(CORRELATION_HEADER);

                eventPublisher.publish(new TenantAccessViolationEvent(
                                ex.getSessionId(),
                                ex.getRequestTenantId(),
                                ex.getSessionTenantId(),
                                ex.getRequestTenantId(),
                                correlationId));

                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                                "error", ErrorCodes.TENANT_ACCESS_DENIED,
                                "message", TENANT_ACCESS_ERROR_MESSAGE,
                                "timestamp", Instant.now().toString()));
        }

        @ExceptionHandler(CoreException.class)
        public ResponseEntity<Map<String, Object>> handleCoreException(CoreException ex) {
                return ResponseEntity.status(ex.getStatus()).body(Map.of(
                                "error", ex.getErrorCode(),
                                "message", ex.getMessage(),
                                "timestamp", Instant.now().toString()));
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                                "error", ErrorCodes.INTERNAL_ERROR,
                                "message", "An unexpected error occurred",
                                "timestamp", Instant.now().toString()));
        }
}
