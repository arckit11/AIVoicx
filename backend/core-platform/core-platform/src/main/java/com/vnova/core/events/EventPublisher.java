package com.vnova.core.events;

/**
 * Platform-wide event publisher abstraction.
 *
 * <p>
 * Implementations may delegate to Spring's {@code ApplicationEventPublisher},
 * a message broker, or a simple in-memory fan-out. This interface keeps
 * domain code decoupled from the delivery mechanism.
 * </p>
 */
@FunctionalInterface
public interface EventPublisher {

    /**
     * Publishes an event to all registered listeners.
     *
     * @param event the event to publish (typically a {@code BaseEvent} subclass)
     */
    void publish(Object event);
}
