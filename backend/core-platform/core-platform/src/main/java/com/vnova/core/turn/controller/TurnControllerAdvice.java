package com.vnova.core.turn.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.api.dto.ErrorResponse;
import com.vnova.core.turn.exception.SessionNotFoundException;

import java.util.UUID;

/**
 * Centralized exception handler for TurnController validation errors.
 */
@RestControllerAdvice(assignableTypes = TurnController.class)
public class TurnControllerAdvice {

    private UUID extractCorrelationId(ServerWebExchange exchange) {
        String header = exchange.getRequest().getHeaders().getFirst("X-Correlation-ID");
        if (header != null) {
            try { return UUID.fromString(header); } catch (Exception ignored) {}
        }
        return UUID.randomUUID();
    }

    /**
     * Handles Jakarta Bean Validation errors thrown when processing reactive bodies.
     */
    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ApiResponse<Void>>> handleValidationExceptions(WebExchangeBindException ex, ServerWebExchange exchange) {
        
        String errorMessage = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .findFirst() // Take the first validation error that failed
                .orElse("Invalid request payload");

        ErrorResponse error = new ErrorResponse("VALIDATION_FAILED", errorMessage);
        
        return Mono.just(ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(error, extractCorrelationId(exchange))));
    }

    /**
     * Handles manual validation rejections (like file size/format checks).
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public Mono<ResponseEntity<ApiResponse<Void>>> handleIllegalArgument(IllegalArgumentException ex, ServerWebExchange exchange) {
        ErrorResponse error = new ErrorResponse("VALIDATION_FAILED", ex.getMessage());
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(error, extractCorrelationId(exchange))));
    }

    /**
     * Handles cases where the provided session_id does not exist.
     */
    @ExceptionHandler(SessionNotFoundException.class)
    public Mono<ResponseEntity<ApiResponse<Void>>> handleSessionNotFound(SessionNotFoundException ex, ServerWebExchange exchange) {
        ErrorResponse error = new ErrorResponse("SESSION_NOT_FOUND", ex.getMessage());
        return Mono.just(ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(error, extractCorrelationId(exchange))));
    }

    /**
     * Handles cases where a stream is requested for a non-existent turn.
     */
    @ExceptionHandler(com.vnova.core.turn.exception.TurnNotFoundException.class)
    public Mono<ResponseEntity<ApiResponse<Void>>> handleTurnNotFound(com.vnova.core.turn.exception.TurnNotFoundException ex, ServerWebExchange exchange) {
        ErrorResponse error = new ErrorResponse("TURN_NOT_FOUND", ex.getMessage());
        return Mono.just(ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(error, extractCorrelationId(exchange))));
    }

    /**
     * Handles cases where the TTS pipeline has not yet written the audio response.
     */
    @ExceptionHandler(com.vnova.core.turn.exception.AudioNotReadyException.class)
    public Mono<ResponseEntity<java.util.Map<String, String>>> handleAudioNotReady(com.vnova.core.turn.exception.AudioNotReadyException ex) {
        return Mono.just(ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(java.util.Map.of(
                        "status", "PROCESSING",
                        "message", ex.getMessage()
                )));
    }
}

