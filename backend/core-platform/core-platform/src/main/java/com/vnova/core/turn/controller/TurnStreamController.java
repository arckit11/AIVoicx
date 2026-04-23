package com.vnova.core.turn.controller;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.vnova.core.turn.stream.StreamEventPayload;
import com.vnova.core.turn.stream.StreamEventType;
import com.vnova.core.turn.stream.TurnStreamRegistry;

/**
 * REST Controller for streaming turn updates to clients via Server-Sent Events (SSE).
 *
 * <p>Clients connect to this endpoint to subscribe to real-time updates about
 * turn processing progress. Multiple clients can subscribe to the same turn;
 * each receives independent SSE streams.</p>
 */
@RestController
@RequestMapping("/v1/turns")
public class TurnStreamController {

    private static final Logger log = LoggerFactory.getLogger(TurnStreamController.class);
    private static final long SSE_TIMEOUT_MS = 5 * 60 * 1000L; // 5 minutes

    private final TurnStreamRegistry streamRegistry;

    public TurnStreamController(TurnStreamRegistry streamRegistry) {
        this.streamRegistry = streamRegistry;
    }

    /**
     * Establishes a Server-Sent Events connection for streaming turn updates.
     *
     * <p>The client opens a persistent connection to this endpoint and receives
     * real-time events as the turn is processed in the background. Events include:</p>
     * <ul>
     * <li>TURN_PROCESSING - Initial event; processing has started</li>
     * <li>TURN_RESPONSE_READY - LLM response received and validated</li>
     * <li>TURN_FAILED - Processing failed</li>
     * </ul>
     *
     * <p>Connection timeout is {@value #SSE_TIMEOUT_MS}ms. Clients are expected to
     * implement reconnection with exponential backoff.</p>
     *
     * @param turnId the turn ID to subscribe to
     * @return an SseEmitter for streaming events
     */
    @GetMapping(value = "/{turnId}/stream")
    public SseEmitter streamTurnUpdates(@PathVariable("turnId") UUID turnId) {
        log.debug("New SSE client connected | turn_id={}", turnId);

        // Create an SseEmitter with a 5-minute timeout
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);

        // Register the emitter in the registry
        streamRegistry.registerEmitter(turnId, emitter);
        log.debug("SSE emitter registered in stream registry | turn_id={} | total_subscribers={}",
                turnId, streamRegistry.getSubscriberCount(turnId));

        // Send initial TURN_PROCESSING event to indicate subscription was successful
        try {
            StreamEventPayload initialPayload = new StreamEventPayload(
                turnId.toString(),
                StreamEventType.TURN_PROCESSING,
                "Turn processing started; waiting for LLM response"
            );
            SseEmitter.SseEventBuilder event = SseEmitter.event()
                .id(turnId.toString())
                .name("TURN_PROCESSING")
                .data(initialPayload)
                .reconnectTime(5000L);

            emitter.send(event);
            log.trace("Initial TURN_PROCESSING event sent | turn_id={}", turnId);

        } catch (IOException e) {
            log.warn("Failed to send initial event (client may have disconnected immediately) | turn_id={}", turnId);
            streamRegistry.unregisterEmitter(turnId, emitter);
            throw new RuntimeException("Failed to initialize SSE stream", e);
        }

        // Set up completion and error callbacks
        emitter.onCompletion(() -> {
            log.debug("SSE client completed/disconnected | turn_id={}", turnId);
            streamRegistry.unregisterEmitter(turnId, emitter);
        });

        emitter.onTimeout(() -> {
            log.debug("SSE client timeout (5 minutes) | turn_id={}", turnId);
            streamRegistry.unregisterEmitter(turnId, emitter);
            try {
                emitter.complete();
            } catch (Exception e) {
                log.trace("Error completing emitter on timeout | turn_id={}", turnId);
            }
        });

        emitter.onError(throwable -> {
            log.debug("SSE client error | turn_id={} | error={}", turnId, throwable.getMessage());
            streamRegistry.unregisterEmitter(turnId, emitter);
        });

        return emitter;
    }
}
