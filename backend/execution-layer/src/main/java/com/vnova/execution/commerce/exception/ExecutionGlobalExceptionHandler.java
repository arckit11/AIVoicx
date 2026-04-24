package com.vnova.execution.commerce.exception;

import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.vnova.execution.commerce.model.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Global exception handler for all commerce operations.
 * 
 * ✓ CONSISTENT: All exceptions return standardized ErrorResponse format
 * ✓ TRACEABLE: Every error includes correlation_id and path
 * ✓ LOGGED: All exceptions logged for debugging
 * ✓ CONTRACT ENFORCED: Validation failures produce consistent error codes
 * 
 * Error Codes:
 * - VALIDATION_FAILED: Request validation failed (400)
 * - INVALID_PAYMENT_TOKEN: Payment token format invalid (400)
 * - ITEM_NOT_FOUND: Product/cart item not found (404)
 * - INSUFFICIENT_STOCK: Out of stock (409)
 * - INTERNAL_ERROR: Unexpected server error (500)
 */
@Component("executionCommerceGlobalExceptionHandler")
@ControllerAdvice
public class ExecutionGlobalExceptionHandler {

    
    private static final Logger log = LoggerFactory.getLogger(ExecutionGlobalExceptionHandler.class);
/**
     * Handle Bean Validation constraint violations.
     * E.g., @NotBlank, @Pattern, @Min, @Max violations
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {
        
        String validationErrors = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("; "));
        
        log.warn("Validation error: {}", validationErrors);
        
        ErrorResponse error = ErrorResponse.of(
                "VALIDATION_FAILED",
                "Request validation failed: " + validationErrors,
                extractCorrelationId(request),
                request.getRequestURI()
        );
        
        return ResponseEntity.badRequest().body(error);
    }

    /**
     * Handle MethodArgumentNotValid (RequestBody @Valid fails).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        
        String validationErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        
        log.warn("Request body validation error: {}", validationErrors);
        
        ErrorResponse error = ErrorResponse.of(
                "VALIDATION_FAILED",
                "Request body validation failed: " + validationErrors,
                extractCorrelationId(request),
                request.getRequestURI()
        );
        
        return ResponseEntity.badRequest().body(error);
    }

    /**
     * Handle IllegalArgumentException (custom validation logic).
     * E.g., payment token format validation in plugins
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request) {
        
        String errorCode = determineErrorCode(ex.getMessage());
        
        log.warn("Illegal argument: {}", ex.getMessage());
        
        ErrorResponse error = ErrorResponse.of(
                errorCode,
                ex.getMessage(),
                extractCorrelationId(request),
                request.getRequestURI()
        );
        
        return ResponseEntity.badRequest().body(error);
    }

    /**
     * Handle ItemNotFoundException (product not found, etc).
     */
    @ExceptionHandler(ItemNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<ErrorResponse> handleItemNotFound(
            ItemNotFoundException ex,
            HttpServletRequest request) {
        
        log.warn("Item not found: {}", ex.getMessage());
        
        ErrorResponse error = ErrorResponse.of(
                "ITEM_NOT_FOUND",
                ex.getMessage(),
                extractCorrelationId(request),
                request.getRequestURI()
        );
        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    /**
     * Handle UnsupportedActionException (unknown or unsupported action).
     * 
     * TRIGGERED BY:
     * - Action is null
     * - Action is not in enum (should not happen at HTTP level)
     * - Action not supported by dispatcher (default case in switch)
     * 
     * RESPONSE: 400 BAD_REQUEST with UNSUPPORTED_ACTION error code
     */
    @ExceptionHandler(UnsupportedActionException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleUnsupportedAction(
            UnsupportedActionException ex,
            HttpServletRequest request) {
        
        log.warn("Unsupported action: {}", ex.getMessage());
        
        ErrorResponse error = ErrorResponse.of(
                "UNSUPPORTED_ACTION",
                ex.getMessage(),
                extractCorrelationId(request),
                request.getRequestURI()
        );
        
        return ResponseEntity.badRequest().body(error);
    }

    /**
     * Handle InsufficientStockException (out of stock).
     */
    @ExceptionHandler(InsufficientStockException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ResponseEntity<ErrorResponse> handleInsufficientStock(
            InsufficientStockException ex,
            HttpServletRequest request) {
        
        log.warn("Insufficient stock: {}", ex.getMessage());
        
        ErrorResponse error = ErrorResponse.of(
                "INSUFFICIENT_STOCK",
                ex.getMessage(),
                extractCorrelationId(request),
                request.getRequestURI()
        );
        
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    /**
     * Catch-all for unexpected exceptions.
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {
        
        log.error("Unexpected error", ex);
        
        ErrorResponse error = ErrorResponse.of(
                "INTERNAL_ERROR",
                "An unexpected error occurred: " + ex.getClass().getSimpleName(),
                extractCorrelationId(request),
                request.getRequestURI()
        );
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    /**
     * Extract correlation ID from request headers, or generate one.
     */
    private String extractCorrelationId(HttpServletRequest request) {
        String correlationId = request.getHeader("X-Correlation-ID");
        if (correlationId == null || correlationId.isEmpty()) {
            correlationId = "auto-" + System.currentTimeMillis();
        }
        return correlationId;
    }

    /**
     * Determine error code based on exception message.
     */
    private String determineErrorCode(String message) {
        if (message != null) {
            if (message.contains("payment token")) {
                return "INVALID_PAYMENT_TOKEN";
            }
            if (message.contains("stock")) {
                return "INSUFFICIENT_STOCK";
            }
            if (message.contains("not found")) {
                return "ITEM_NOT_FOUND";
            }
        }
        return "VALIDATION_FAILED";
    }
}
