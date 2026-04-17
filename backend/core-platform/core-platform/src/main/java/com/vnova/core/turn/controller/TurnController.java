package com.vnova.core.turn.controller;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.turn.dto.CreateTurnRequest;
import com.vnova.core.turn.dto.QueuedTurnResponse;
import com.vnova.core.turn.logging.TurnLoggingContext;
import com.vnova.core.turn.service.TurnService;
import com.vnova.observability.logging.LogConstants;

import jakarta.validation.Valid;
import reactor.core.publisher.Mono;

/**
 * REST API Controller for handling conversation turns.
 * 
 * <p>Design Principles:
 * 1. Never fails silently - all errors are properly logged and returned
 * 2. Correlation ID is retrieved from MDC (set by CorrelationIdFilter early)
 * 3. Request validation happens at service layer with detailed error messages
 * 4. Turn creation is async - this controller only queues the turn
 * </p>
 */
@RestController
@RequestMapping("/v1/turns")
public class TurnController {

    private static final Logger log = LoggerFactory.getLogger(TurnController.class);

    private final TurnService turnService;

    public TurnController(TurnService turnService) {
        this.turnService = turnService;
    }

    /**
     * Endpoint to accept a new user input turn.
     *
     * @param request the structured JSON payload containing the turn
     * @return 202 Accepted immediately after turn persistence
     */
    @PostMapping
    public Mono<ResponseEntity<ApiResponse<QueuedTurnResponse>>> createTurn(
            @Valid @RequestBody CreateTurnRequest request) {

        // Correlation ID is already in MDC from CorrelationIdFilter
        String correlationIdStr = MDC.get(LogConstants.REQUEST_ID);
        UUID correlationId = correlationIdStr != null ? UUID.fromString(correlationIdStr) : UUID.randomUUID();

        log.info("Received turn creation request | session_id={} | input_type={} | correlation_id={}", 
                request.sessionId(), request.inputType(), correlationId);
        log.debug("Turn request details | content_length={} | metadata_present={} | correlation_id={}",
                request.inputContent().length(), request.metadata() != null, correlationId);

        final UUID finalCorrelationId = correlationId;

        // Wrap entire operation in defensive error handling
        return Mono.defer(() -> {
            try {
                log.debug("Step 1: Validating turn request | correlation_id={}", finalCorrelationId);
                // Validation happens automatically via @Valid annotation
                
                log.debug("Step 2: Calling TurnService.processTurn | correlation_id={}", finalCorrelationId);
                return turnService.processTurn(request, finalCorrelationId);
            } catch (Throwable e) {
                log.error("Synchronous error in turn controller [correlationId={}] | error_type={} | error_msg={}", 
                        finalCorrelationId, e.getClass().getSimpleName(), e.getMessage(), e);
                return Mono.error(e);
            }
        })
        .doOnError(error -> log.error(
                "Turn processing error [correlationId={}] | error_type={} | error_msg={}",
                finalCorrelationId, error.getClass().getSimpleName(), error.getMessage(), error))
        .map(turn -> {
            log.debug("Step 3: Turn created successfully | turn_id={} | session_id={} | correlation_id={}", 
                    turn.turnId(), turn.sessionId(), finalCorrelationId);
            
            // Defensive logging context creation - NEVER fail the request due to logging
            try {
                log.debug("Step 4: Creating logging context | turn_id={}", turn.turnId());
                TurnLoggingContext loggingContext = TurnLoggingContext.createWithFallbacks(
                        turn.turnId(),
                        turn.sessionId(),
                        turn.tenantId());
                
                if (loggingContext != null) {
                    loggingContext.logTurnRequested(log, finalCorrelationId, request.inputType().toString());
                    loggingContext.logTurnQueued(log);
                    loggingContext.cleanup();
                    log.debug("Step 4: Logging context cleanup complete | turn_id={}", turn.turnId());
                }
            } catch (Exception e) {
                log.warn("Step 4 failed: logging context creation | turn_id={} | error={} | (NOT failing request)",
                        turn.turnId(), e.getMessage());
                // Intentionally swallow this error - logging should never fail the request
            }
            
            // Build response safely
            log.debug("Step 5: Building queued response | turn_id={}", turn.turnId());
            return new QueuedTurnResponse(turn.turnId(), "QUEUED");
        })
        .map(response -> {
            log.debug("Step 6: Creating HTTP 202 response | correlation_id={}", finalCorrelationId);
            return ResponseEntity.accepted().body(ApiResponse.success(response, finalCorrelationId));
        })
        .doOnError(error -> log.error(
                "Final response construction error [correlationId={}] | error_type={} | error_msg={}",
                finalCorrelationId, error.getClass().getSimpleName(), error.getMessage(), error));
    }

    /**
     * TEST ENDPOINT - Public test endpoint for testing turn creation without authentication.
     * This endpoint replicates createTurn() with a fixed tenant and session UUID.
     * 
     * @param request the structured JSON payload
     * @return 202 Accepted with turn response
     * 
     * @deprecated Remove this endpoint after testing defensive error handling
     */
    @Deprecated(forRemoval = true)
    @PostMapping("/test-public")
    public Mono<ResponseEntity<ApiResponse<QueuedTurnResponse>>> testCreateTurn(
            @Valid @RequestBody CreateTurnRequest request) {
        
        log.info("[TEST ENDPOINT] Received test turn creation request | input_type={}", request.inputType());
        
        // Use fixed UUIDs for testing
        UUID testCorrelationId = UUID.randomUUID();
        log.info("[TEST ENDPOINT] Generated test correlationId={}", testCorrelationId);
        
        final UUID finalCorrelationId = testCorrelationId;

        return Mono.defer(() -> {
            try {
                log.debug("[TEST] Step 1: Validating turn request | correlation_id={}", finalCorrelationId);
                
                log.debug("[TEST] Step 2: Calling TurnService.processTurn | correlation_id={}", finalCorrelationId);
                return turnService.processTurn(request, finalCorrelationId);
            } catch (Throwable e) {
                log.error("[TEST] Synchronous error | error_type={} | error_msg={}", 
                        e.getClass().getSimpleName(), e.getMessage(), e);
                return Mono.error(e);
            }
        })
        .doOnError(error -> log.error(
                "[TEST] Turn processing error | error_type={} | error_msg={}",
                error.getClass().getSimpleName(), error.getMessage(), error))
        .map(turn -> {
            log.debug("[TEST] Step 3: Turn created successfully | turn_id={} | session_id={}", 
                    turn.turnId(), turn.sessionId());
            
            try {
                log.debug("[TEST] Step 4: Creating logging context | turn_id={}", turn.turnId());
                TurnLoggingContext loggingContext = TurnLoggingContext.createWithFallbacks(
                        turn.turnId(),
                        turn.sessionId(),
                        turn.tenantId());
                
                if (loggingContext != null) {
                    loggingContext.logTurnRequested(log, finalCorrelationId, request.inputType().toString());
                    loggingContext.logTurnQueued(log);
                    loggingContext.cleanup();
                    log.debug("[TEST] Step 4: Logging context cleanup complete | turn_id={}", turn.turnId());
                }
            } catch (Exception e) {
                log.warn("[TEST] Step 4 failed: logging context creation | error={}", e.getMessage());
            }
            
            log.debug("[TEST] Step 5: Building queued response | turn_id={}", turn.turnId());
            return new QueuedTurnResponse(turn.turnId(), "QUEUED");
        })
        .map(response -> {
            log.debug("[TEST] Step 6: Creating HTTP 202 response");
            return ResponseEntity.accepted().body(ApiResponse.success(response, finalCorrelationId));
        })
        .doOnError(error -> log.error(
                "[TEST] Final response construction error | error_type={} | error_msg={}",
                error.getClass().getSimpleName(), error.getMessage(), error));
    }
}
