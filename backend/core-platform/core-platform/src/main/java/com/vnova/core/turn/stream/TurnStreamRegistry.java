package com.vnova.core.turn.stream;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Thread-safe registry for managing Server-Sent Event emitters per turn.
 *
 * <p>Tracks all active SseEmitter instances for each turn_id, allowing
 * multiple clients to subscribe to the same turn's progress updates.
 * Handles registration, deregistration, and broadcasting to all subscribers.</p>
 */
@Component
public class TurnStreamRegistry {

    private static final Logger log = LoggerFactory.getLogger(TurnStreamRegistry.class);

    // turn_id -> list of SseEmitters
    private final Map<UUID, List<SseEmitter>> emittersByTurn = new ConcurrentHashMap<>();

    /**
     * Registers an SseEmitter for a specific turn.
     *
     * @param turnId the turn ID
     * @param emitter the SseEmitter to register
     */
    public void registerEmitter(UUID turnId, SseEmitter emitter) {
        emittersByTurn
            .computeIfAbsent(turnId, id -> new CopyOnWriteArrayList<>())
            .add(emitter);
        log.debug("SSE emitter registered | turn_id={} | total_emitters={}", 
                turnId, emittersByTurn.get(turnId).size());
    }

    /**
     * Deregisters an SseEmitter for a specific turn.
     *
     * @param turnId the turn ID
     * @param emitter the SseEmitter to deregister
     */
    public void unregisterEmitter(UUID turnId, SseEmitter emitter) {
        List<SseEmitter> emitters = emittersByTurn.get(turnId);
        if (emitters != null) {
            emitters.remove(emitter);
            if (emitters.isEmpty()) {
                emittersByTurn.remove(turnId);
                log.debug("SSE emitter list cleared for turn | turn_id={}", turnId);
            } else {
                log.debug("SSE emitter deregistered | turn_id={} | remaining_emitters={}", 
                        turnId, emitters.size());
            }
        }
    }

    /**
     * Broadcasts an event to all subscribers of a specific turn.
     *
     * @param turnId the turn ID
     * @param eventName the name of the event (for SSE id field)
     * @param payload the event payload to send
     */
    public void broadcast(UUID turnId, String eventName, StreamEventPayload payload) {
        List<SseEmitter> emitters = emittersByTurn.get(turnId);
        if (emitters == null || emitters.isEmpty()) {
            log.debug("No subscribers for turn | turn_id={} | event={}", turnId, eventName);
            return;
        }

        log.debug("Broadcasting SSE event to {} subscribers | turn_id={} | event={}", 
                emitters.size(), turnId, eventName);

        // Remove failed emitters while broadcasting
        List<SseEmitter> failedEmitters = new ArrayList<>();

        for (SseEmitter emitter : emitters) {
            try {
                SseEmitter.SseEventBuilder event = SseEmitter.event()
                    .id(payload.turnId())
                    .name(eventName)
                    .data(payload)
                    .reconnectTime(5000L); // 5 second reconnect timeout

                emitter.send(event);
                log.trace("SSE event sent | turn_id={} | event={}", turnId, eventName);

            } catch (IOException e) {
                log.debug("Failed to send SSE event (client may have disconnected) | turn_id={} | event={} | error={}",
                        turnId, eventName, e.getMessage());
                failedEmitters.add(emitter);
            }
        }

        // Clean up failed emitters
        for (SseEmitter failedEmitter : failedEmitters) {
            unregisterEmitter(turnId, failedEmitter);
        }
    }

    /**
     * Gets the count of active subscribers for a given turn (for monitoring).
     *
     * @param turnId the turn ID
     * @return the number of active emitters for this turn
     */
    public int getSubscriberCount(UUID turnId) {
        List<SseEmitter> emitters = emittersByTurn.get(turnId);
        return emitters != null ? emitters.size() : 0;
    }

    /**
     * Cleans up all emitters for a specific turn (typically on turn completion).
     *
     * @param turnId the turn ID
     */
    public void cleanupTurn(UUID turnId) {
        List<SseEmitter> emitters = emittersByTurn.remove(turnId);
        if (emitters != null && !emitters.isEmpty()) {
            log.debug("Cleaned up {} emitters for turn | turn_id={}", emitters.size(), turnId);
            for (SseEmitter emitter : emitters) {
                try {
                    emitter.complete();
                } catch (Exception e) {
                    log.trace("Error completing emitter | turn_id={}", turnId);
                }
            }
        }
    }
}
