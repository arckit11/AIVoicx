package com.vnova.core.turn.stream;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.vnova.core.events.TurnCompletedEvent;
import com.vnova.core.events.TurnFailedEvent;

/**
 * Listens to turn processing completion/failure events and broadcasts
 * updates to all connected SSE clients for that turn.
 *
 * <p>This enables real-time turn progress updates to frontend clients
 * without exposing the internal event system directly.</p>
 */
@Component
public class TurnStreamEventListener {

    private static final Logger log = LoggerFactory.getLogger(TurnStreamEventListener.class);

    private final TurnStreamRegistry streamRegistry;

    public TurnStreamEventListener(TurnStreamRegistry streamRegistry) {
        this.streamRegistry = streamRegistry;
    }

    /**
     * Listens for TURN_COMPLETED events and broadcasts to SSE subscribers.
     *
     * @param event the completion event
     */
    @EventListener
    public void onTurnCompleted(TurnCompletedEvent event) {
        UUID turnId = UUID.fromString(event.getTurnId());
        log.debug("Broadcasting TURN_COMPLETED to SSE subscribers | turn_id={}", turnId);

        StreamEventPayload payload = new StreamEventPayload(
            event.getTurnId(),
            StreamEventType.TURN_RESPONSE_READY,
            "Turn processing completed successfully",
            new CompletionData(event.getIntent(), event.getAction(), event.getConfidence())
        );

        streamRegistry.broadcast(turnId, "TURN_COMPLETED", payload);
    }

    /**
     * Listens for TURN_FAILED events and broadcasts to SSE subscribers.
     *
     * @param event the failure event
     */
    @EventListener
    public void onTurnFailed(TurnFailedEvent event) {
        UUID turnId = UUID.fromString(event.getTurnId());
        log.debug("Broadcasting TURN_FAILED to SSE subscribers | turn_id={}", turnId);

        StreamEventPayload payload = new StreamEventPayload(
            event.getTurnId(),
            StreamEventType.TURN_FAILED,
            "Turn processing failed: " + event.getFailureReason(),
            new FailureData(event.getFailureReason(), event.getErrorMessage())
        );

        streamRegistry.broadcast(turnId, "TURN_FAILED", payload);
    }

    /**
     * Data transferred in completion payload.
     */
    public record CompletionData(String intent, String action, double confidence) {}

    /**
     * Data transferred in failure payload.
     */
    public record FailureData(String failureReason, String errorMessage) {}
}
