package com.vnova.core.turn.stream;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * Reactive registry for managing turn-specific Server-Sent Event streams.
 */
@Component
public class TurnStreamRegistry {

    private static final Logger log = LoggerFactory.getLogger(TurnStreamRegistry.class);

    private final Map<UUID, Sinks.Many<ServerSentEvent<StreamEventPayload>>> sinksByTurn = new ConcurrentHashMap<>();
    private final Map<UUID, AtomicInteger> subscriberCounts = new ConcurrentHashMap<>();

    public Flux<ServerSentEvent<StreamEventPayload>> openStream(UUID turnId, StreamEventPayload initialPayload) {
        Sinks.Many<ServerSentEvent<StreamEventPayload>> sink = sinksByTurn.computeIfAbsent(
                turnId,
                ignored -> Sinks.many().multicast().directBestEffort());

        int totalSubscribers = subscriberCounts
                .computeIfAbsent(turnId, ignored -> new AtomicInteger())
                .incrementAndGet();

        log.debug("Reactive SSE stream registered | turn_id={} | total_subscribers={}", turnId, totalSubscribers);

        ServerSentEvent<StreamEventPayload> initialEvent = toEvent("TURN_PROCESSING", initialPayload);
        return Flux.concat(Flux.just(initialEvent), sink.asFlux())
                .doFinally(signalType -> unregisterStream(turnId));
    }

    public void broadcast(UUID turnId, String eventName, StreamEventPayload payload) {
        Sinks.Many<ServerSentEvent<StreamEventPayload>> sink = sinksByTurn.get(turnId);
        if (sink == null) {
            log.debug("No subscribers for turn | turn_id={} | event={}", turnId, eventName);
            return;
        }

        Sinks.EmitResult result = sink.tryEmitNext(toEvent(eventName, payload));
        if (result.isFailure()) {
            log.debug("Failed to emit reactive SSE event | turn_id={} | event={} | result={}",
                    turnId, eventName, result);
        } else {
            log.trace("Reactive SSE event sent | turn_id={} | event={}", turnId, eventName);
        }
    }

    public int getSubscriberCount(UUID turnId) {
        AtomicInteger count = subscriberCounts.get(turnId);
        return count != null ? count.get() : 0;
    }

    public void cleanupTurn(UUID turnId) {
        Sinks.Many<ServerSentEvent<StreamEventPayload>> sink = sinksByTurn.remove(turnId);
        subscriberCounts.remove(turnId);
        if (sink != null) {
            sink.tryEmitComplete();
            log.debug("Cleaned up reactive SSE sink for turn | turn_id={}", turnId);
        }
    }

    private void unregisterStream(UUID turnId) {
        AtomicInteger count = subscriberCounts.get(turnId);
        if (count == null) {
            return;
        }

        int remaining = count.decrementAndGet();
        if (remaining <= 0) {
            subscriberCounts.remove(turnId);
            sinksByTurn.remove(turnId);
            log.debug("Reactive SSE sink cleared for turn | turn_id={}", turnId);
        } else {
            log.debug("Reactive SSE stream deregistered | turn_id={} | remaining_subscribers={}", turnId, remaining);
        }
    }

    private ServerSentEvent<StreamEventPayload> toEvent(String eventName, StreamEventPayload payload) {
        return ServerSentEvent.<StreamEventPayload>builder()
                .id(payload.turnId())
                .event(eventName)
                .data(payload)
                .comment("retry=" + Duration.ofSeconds(5).toMillis())
                .build();
    }
}
