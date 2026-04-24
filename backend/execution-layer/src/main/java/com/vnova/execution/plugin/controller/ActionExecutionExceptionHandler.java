package com.vnova.execution.plugin.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.vnova.execution.commerce.exception.UnsupportedActionException;
import com.vnova.execution.plugin.formatter.ExecutionResponseFormatter;
import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ExecutionErrorCode;
import com.vnova.execution.plugin.model.ExecutionResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Global exception handler for action execution layer.
 *
 * Handles all validation and request parsing errors for the /execute-action endpoint.
 */
@RestControllerAdvice(basePackages = "com.vnova.execution.plugin.controller")
public class ActionExecutionExceptionHandler {

    
    private static final Logger log = LoggerFactory.getLogger(ActionExecutionExceptionHandler.class);
private final ExecutionResponseFormatter formatter;

    public ActionExecutionExceptionHandler(ExecutionResponseFormatter formatter) {
        this.formatter = formatter;
    }

    /**
     * Handle Bean Validation constraint violations.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ExecutionResponse> handleValidationException(
            MethodArgumentNotValidException ex) {

        List<String> validationErrors = new ArrayList<>();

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

        log.warn("Request validation failed. Errors: {}", validationErrors);

        String message = "Request validation failed: " + String.join("; ", validationErrors);
        ExecutionResponse errorResponse = formatter.error(
            ExecutionErrorCode.VALIDATION_ERROR,
            message,
            resolveSessionId(ex.getBindingResult().getTarget())
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    /**
     * Handle malformed JSON in request body.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ExecutionResponse> handleJsonException(
            HttpMessageNotReadableException ex) {

        Throwable rootCause = ex.getRootCause();
        String causeMessage = rootCause != null ? rootCause.getMessage() : ex.getMessage();
        log.warn("Invalid JSON in request. Cause: {}", causeMessage);

        ExecutionResponse errorResponse = formatter.error(
            ExecutionErrorCode.VALIDATION_ERROR,
            "Request body contains invalid JSON or cannot be deserialized to ActionExecutionRequest. " +
            "Expected format: {\"action\": \"...\", \"payload\": {...}, \"session_id\": \"...\"}",
            null
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    @ExceptionHandler(UnsupportedActionException.class)
    public ResponseEntity<ExecutionResponse> handleUnsupportedAction(
            UnsupportedActionException ex) {

        log.warn("Unsupported action. Error: {}", ex.getMessage());

        ExecutionResponse errorResponse = formatter.error(
            ExecutionErrorCode.UNSUPPORTED_ACTION,
            ex.getMessage(),
            null
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ExecutionResponse> handleInvalidPayload(
            IllegalArgumentException ex) {

        log.warn("Invalid payload. Error: {}", ex.getMessage());

        ExecutionResponse errorResponse = formatter.error(
            ExecutionErrorCode.INVALID_PAYLOAD,
            ex.getMessage(),
            null
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    /**
     * Generic exception handler for other unexpected errors.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExecutionResponse> handleGenericException(
            Exception ex) {

        log.error("Unexpected error processing request. Error: {}",
                  ex.getMessage(),
                  ex);

        ExecutionResponse errorResponse = formatter.error(
            ExecutionErrorCode.INTERNAL_ERROR,
            "An unexpected error occurred processing your request. Please try again.",
            null
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse);
    }

    private String resolveSessionId(Object target) {
        if (target instanceof ActionExecutionRequest actionRequest) {
            if (actionRequest.getSessionId() != null && !actionRequest.getSessionId().isBlank()) {
                return actionRequest.getSessionId();
            }
        }
        return null;
    }

}
