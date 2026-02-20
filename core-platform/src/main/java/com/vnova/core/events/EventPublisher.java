package com.vnova.core.events;

import com.vnova.observability.event.BaseEvent;

/**
 * Interface for publishing domain events asynchronously.
 */
public interface EventPublisher {

    void publish(BaseEvent event);
}
