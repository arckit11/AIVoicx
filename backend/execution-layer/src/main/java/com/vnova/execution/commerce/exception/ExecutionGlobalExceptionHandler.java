package com.vnova.execution.commerce.exception;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ServerWebExchange;

import com.vnova.execution.commerce.model.ErrorResponse;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

/**
 * Global exception handler for all commerce operations (Reactive/WebFlux).
 *
 * Error Codes:
 * - VALIDATION_FAILED: Request validation failed (400)
 * - INVALID_PAYMENT_TOKEN: Payment token format invalid (400)
 * - ITEM_NOT_FOUND: Product/cart item not found (404)
 * - INSUFFICIENT_STOCK: Out of stock (409)
 * - INTERNAL_ERROR: Unexpected server error (500)
 */
@ControllerAdvice
public class ExecutionGlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ExecutionGlobalExceptionHandler.class);

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            ServerWebExchange exchange) {

        String validationErrors = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("; "));

        log.warn("Validation error: {}", validationErrors);

        ErrorResponse error = ErrorResponse.of(
                "VALIDATION_FAILED",
                "Request validation failed: " + validationErrors,
                extractCorrelationId(exchange),
                exchange.getRequest().getPath().value()
        );

        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            ServerWebExchange exchange) {

        String validationErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        log.warn("Request body validation error: {}", validationErrors);

        ErrorResponse error = ErrorResponse.of(
                "VALIDATION_FAILED",
                "Request body validation failed: " + validationErrors,
                extractCorrelationId(exchange),
                exchange.getRequest().getPath().value()
        );

        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            ServerWebExchange exchange) {

        String errorCode = determineErrorCode(ex.getMessage());

        log.warn("Illegal argument: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.of(
                errorCode,
                ex.getMessage(),
                extractCorrelationId(exchange),
                exchange.getRequest().getPath().value()
        );

        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(ItemNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<ErrorResponse> handleItemNotFound(
            ItemNotFoundException ex,
            ServerWebExchange exchange) {

        log.warn("Item not found: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.of(
                "ITEM_NOT_FOUND",
                ex.getMessage(),
                extractCorrelationId(exchange),
                exchange.getRequest().getPath().value()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(InsufficientStockException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ResponseEntity<ErrorResponse> handleInsufficientStock(
            InsufficientStockException ex,
            ServerWebExchange exchange) {

        log.warn("Insufficient stock: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.of(
                "INSUFFICIENT_STOCK",
                ex.getMessage(),
                extractCorrelationId(exchange),
                exchange.getRequest().getPath().value()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            ServerWebExchange exchange) {

        log.error("Unexpected error", ex);

        ErrorResponse error = ErrorResponse.of(
                "INTERNAL_ERROR",
                "An unexpected error occurred: " + ex.getClass().getSimpleName(),
                extractCorrelationId(exchange),
                exchange.getRequest().getPath().value()
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    private String extractCorrelationId(ServerWebExchange exchange) {
        String correlationId = exchange.getRequest().getHeaders().getFirst("X-Correlation-ID");
        if (correlationId == null || correlationId.isEmpty()) {
            correlationId = "auto-" + System.currentTimeMillis();
        }
        return correlationId;
    }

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
