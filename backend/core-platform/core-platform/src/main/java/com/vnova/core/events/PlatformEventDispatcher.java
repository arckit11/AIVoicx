package com.vnova.core.events;

import com.vnova.core.authorization.RequestContext;
import com.vnova.observability.event.BaseEvent;
import reactor.core.publisher.Mono;

import java.util.function.Function;

/**
 * Unified dispatcher for all platform events.
 * 
 * <p>Handles automatic enrichment of events with correlation context from Reactor Context
 * and routes them to the appropriate delivery channel (sync/async).</p>
 */
public interface PlatformEventDispatcher {

    /**
     * Publishes an event by enriching it with the current reactive context.
     * 
     * @param eventFactory function that creates the event given a RequestContext
     * @return a Mono that completes when the event is handed off to the multicaster
     */
    <T extends BaseEvent> Mono<Void> publish(Function<RequestContext, T> eventFactory);

    /**
     * Publishes an event directly. Useful when context is already known.
     * 
     * @param event the event to publish
     */
    void publish(BaseEvent event);
}
