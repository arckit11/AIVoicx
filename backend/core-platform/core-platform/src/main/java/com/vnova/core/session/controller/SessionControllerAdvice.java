package com.vnova.core.session.controller;

import com.vnova.core.exception.ApiError;
import com.vnova.core.exception.CoreException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.util.stream.Collectors;

/**
 * Centralized exception handler for the Session API.
 *
 * <p>Maps known exceptions to standardized HTTP error responses:
 * <ul>
 *   <li>{@link WebExchangeBindException} → 400 Bad Request (validation errors)</li>
 *   <li>{@link CoreException} → dynamic HTTP status from the exception</li>
 *   <li>{@link Exception} → 500 Internal Server Error (catch-all)</li>
 * </ul>
 * </p>
 */
@ControllerAdvice(assignableTypes = SessionController.class)
public class SessionControllerAdvice {

    private static final Logger log = LoggerFactory.getLogger(SessionControllerAdvice.class);

    /**
     * Handles Jakarta Bean Validation failures from {@code @Valid} binding.
     * Aggregates all field error messages into a single response.
     */
    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ApiError> handleValidationException(WebExchangeBindException ex) {
        String details = ex.getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));

        log.warn("Validation failed for session creation: {}", details);

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ApiError("VALIDATION_FAILED", details));
    }

    /**
     * Handles domain-specific {@link CoreException} errors.
     * Uses the HTTP status carried by the exception.
     */
    @ExceptionHandler(CoreException.class)
    public ResponseEntity<ApiError> handleCoreException(CoreException ex) {
        log.warn("Core exception during session operation: {} — {}", ex.getErrorCode(), ex.getMessage());

        return ResponseEntity
                .status(ex.getStatus())
                .body(new ApiError(ex.getErrorCode(), ex.getMessage()));
    }

    /**
     * Catch-all handler for unexpected errors.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGenericException(Exception ex) {
        log.error("Unexpected error during session operation: {}", ex.getMessage(), ex);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("INTERNAL_ERROR", "An unexpected error occurred"));
    }
}
