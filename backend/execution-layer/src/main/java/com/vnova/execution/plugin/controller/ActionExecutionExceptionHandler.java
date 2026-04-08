package com.vnova.execution.plugin.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.vnova.execution.plugin.model.ActionExecutionErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/**
 * Global exception handler for action execution layer.
 *
 * Handles all validation and request parsing errors for the /execute-action endpoint.
 *
 * CONTRACT:
 * - All validation errors return 400 BAD REQUEST
 * - All responses follow ActionExecutionErrorResponse format
 * - Error codes are standardized for client handling
 * - No business logic errors handled here (only schema/input contract)
 *
 * ERROR CODES:
 * - VALIDATION_ERROR: Request field validation failed
 * - INVALID_JSON: Malformed JSON in request body
 * - INVALID_REQUEST: Other request format issues
 *
 * ✓ STRUCTURED: All errors follow standard format
 * ✓ LOGGED: All errors logged for debugging
 * ✓ TRACEABLE: Includes request path and timestamp
 */
@Slf4j
@RestControllerAdvice(basePackages = "com.vnova.execution.plugin.controller")
public class ActionExecutionExceptionHandler {

    /**
     * Handle Bean Validation constraint violations.
     *
     * Triggered when @Valid annotation detects validation violations:
     * - @NotBlank violations
     * - @NotNull violations
     * - Any other constraint violations
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ActionExecutionErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        List<String> validationErrors = new ArrayList<>();

        // Extract all validation error messages
        ex.getBindingResult().getFieldErrors().forEach(error ->
                validationErrors.add(
                        "Field '" + error.getField() + "': " + error.getDefaultMessage()
                )
        );

        ex.getBindingResult().getGlobalErrors().forEach(error ->
                validationErrors.add(
                        "Object '" + error.getObjectName() + "': " + error.getDefaultMessage()
                )
        );

        log.warn("Request validation failed. Path: {}. Errors: {}", request.getRequestURI(), validationErrors);

        ActionExecutionErrorResponse errorResponse = new ActionExecutionErrorResponse(
                "VALIDATION_ERROR",
                "Request validation failed. Check 'validation_errors' for details.",
                validationErrors,
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    /**
     * Handle malformed JSON in request body.
     *
     * Triggered when the JSON cannot be parsed or mapped to ActionExecutionRequest:
     * - Invalid JSON structure
     * - Missing required fields during deserialization
     * - Type mismatch (e.g., action is a number instead of string)
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ActionExecutionErrorResponse> handleJsonException(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        log.warn("Invalid JSON in request. Path: {}. Cause: {}", 
                 request.getRequestURI(), 
                 ex.getRootCause() != null ? ex.getRootCause().getMessage() : ex.getMessage());

        ActionExecutionErrorResponse errorResponse = new ActionExecutionErrorResponse(
                "INVALID_JSON",
                "Request body contains invalid JSON or cannot be deserialized to ActionExecutionRequest. " +
                "Expected format: {\"action\": \"...\", \"payload\": {...}, \"session_id\": \"...\"}",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    /**
     * Generic exception handler for other unexpected errors.
     *
     * Fallback for any unexpected exceptions not caught by specific handlers.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ActionExecutionErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {

        log.error("Unexpected error processing request. Path: {}. Error: {}", 
                  request.getRequestURI(), 
                  ex.getMessage(), 
                  ex);

        ActionExecutionErrorResponse errorResponse = new ActionExecutionErrorResponse(
                "INTERNAL_ERROR",
                "An unexpected error occurred processing your request. Please try again.",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse);
    }

}
