package com.vnova.core.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.vnova.observability.logging.LogConstants;

/**
 * Global exception handler for security-related exceptions.
 * Intercepts tenant and authentication exceptions thrown during normal
 * controller processing and converts them into structured ErrorResponse configurations.
 */
@RestControllerAdvice
public class SecurityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(SecurityExceptionHandler.class);

    @ExceptionHandler(MissingTenantContextException.class)
    public ResponseEntity<ErrorResponse> handleMissingTenantContext(MissingTenantContextException ex) {
        log.warn("[SECURITY] Missing tenant context: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ErrorResponse.build("MISSING_TENANT_CONTEXT", ex.getMessage(), resolveCorrelationId()));
    }

    @ExceptionHandler(TenantAccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleTenantAccessDenied(TenantAccessDeniedException ex) {
        log.warn("[SECURITY] Tenant access denied: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.build("TENANT_ACCESS_DENIED", ex.getMessage(), resolveCorrelationId()));
    }

    @ExceptionHandler(TenantAccessViolationException.class)
    public ResponseEntity<ErrorResponse> handleTenantAccessViolation(TenantAccessViolationException ex) {
        log.error("[SECURITY] Tenant access violation: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.build("TENANT_ACCESS_VIOLATION", "Access to this resource is denied.", resolveCorrelationId()));
    }

    @ExceptionHandler(TenantContextMissingException.class)
    public ResponseEntity<ErrorResponse> handleTenantContextMissing(TenantContextMissingException ex) {
        log.warn("[SECURITY] Tenant context missing: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ErrorResponse.build("TENANT_CONTEXT_MISSING", ex.getMessage(), resolveCorrelationId()));
    }

    private String resolveCorrelationId() {
        return MDC.get(LogConstants.REQUEST_ID);
    }
}
