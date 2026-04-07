package com.vnova.core.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.vnova.observability.logging.LogConstants;

/**
 * Standard Global REST exception interception pipeline.
 * Catches all runtime misconfigurations and cascades into stable ErrorResponse structures.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException ex) {
        String correlationId = resolveCorrelationId();
        log.warn("[API_ERROR] Illegal argument provided [correlationId={}]: {}", correlationId, ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.build("INVALID_ARGUMENT", ex.getMessage(), correlationId));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
        String correlationId = resolveCorrelationId();
        log.warn("[API_ERROR] Request validation failed [correlationId={}]: {}", correlationId, ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.build("VALIDATION_ERROR", "Request payload failed semantic validation checking.", correlationId));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        String correlationId = resolveCorrelationId();
        log.warn("[API_ERROR] Type mismatch for property [correlationId={}]: {}", correlationId, ex.getPropertyName());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.build("INVALID_PARAMETER_TYPE", String.format("Parameter '%s' provided with invalid type.", ex.getPropertyName()), correlationId));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        String correlationId = resolveCorrelationId();
        log.error("[API_ERROR] Unhandled server fault globally escaped [correlationId={}]: ", correlationId, ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.build("INTERNAL_SERVER_ERROR", "An unexpected system fault occurred gracefully.", correlationId));
    }

    private String resolveCorrelationId() {
        return MDC.get(LogConstants.REQUEST_ID);
    }
}
