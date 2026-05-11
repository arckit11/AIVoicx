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

import com.vnova.core.turn.exception.SessionNotFoundException;
import com.vnova.core.turn.exception.TurnNotFoundException;
import com.vnova.observability.logging.LogConstants;

/**
 * Centralized Global REST exception interception pipeline.
 * 
 * <p>Ensures that:
 * 1. All exceptions are caught and converted to structured error responses
 * 2. Correlation ID is ALWAYS included (from MDC, never "UNKNOWN")
 * 3. Appropriate HTTP status codes are returned
 * 4. All errors are logged for observability
 * </p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequestException(BadRequestException ex) {
        String correlationId = resolveCorrelationId();
        log.warn("[API_ERROR] Bad request [correlationId={}]: {}", correlationId, ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.build(ex.getErrorCode(), ex.getMessage(), correlationId));
    }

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

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSessionNotFoundException(SessionNotFoundException ex) {
        String correlationId = resolveCorrelationId();
        log.warn("[API_ERROR] Session not found [correlationId={}]: {}", correlationId, ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.build("SESSION_NOT_FOUND", ex.getMessage(), correlationId));
    }

    @ExceptionHandler(TurnNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTurnNotFoundException(TurnNotFoundException ex) {
        String correlationId = resolveCorrelationId();
        log.warn("[API_ERROR] Turn not found [correlationId={}]: {}", correlationId, ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.build("TURN_NOT_FOUND", ex.getMessage(), correlationId));
    }

    @ExceptionHandler(CoreException.class)
    public ResponseEntity<ErrorResponse> handleCoreException(CoreException ex) {
        String correlationId = resolveCorrelationId();
        log.warn("[API_ERROR] Core exception [correlationId={}] code={} status={} message={}",
                correlationId, ex.getErrorCode(), ex.getStatus(), ex.getMessage());
        return ResponseEntity
                .status(ex.getStatus())
                .body(ErrorResponse.build(ex.getErrorCode(), ex.getMessage(), correlationId));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        String correlationId = resolveCorrelationId();
        log.error("[API_ERROR] Unhandled server fault globally escaped [correlationId={}]: ", correlationId, ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.build("INTERNAL_SERVER_ERROR", "An unexpected system fault occurred gracefully.", correlationId));
    }

    /**
     * Resolves correlation ID from MDC.
     * Falls back to a generated UUID if not present (should not happen due to CorrelationIdFilter).
     * Never returns null or "UNKNOWN".
     */
    private String resolveCorrelationId() {
        String correlationId = MDC.get(LogConstants.REQUEST_ID);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = java.util.UUID.randomUUID().toString();
            log.debug("[FALLBACK] No correlation ID in MDC, generated: {}", correlationId);
        }
        return correlationId;
    }
}
