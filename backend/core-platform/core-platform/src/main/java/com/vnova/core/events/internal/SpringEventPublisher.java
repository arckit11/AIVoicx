package com.vnova.core.events.internal;

import java.util.Objects;

import com.vnova.observability.event.BaseEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.PlatformEventDispatcher;

/**
 * Production {@link EventPublisher} implementation.
 * Delegates to {@link PlatformEventDispatcher} for base events to ensure context propagation.
 */
@Component
public class SpringEventPublisher implements EventPublisher {

    private final ApplicationEventPublisher delegate;
    private final PlatformEventDispatcher dispatcher;

    public SpringEventPublisher(ApplicationEventPublisher delegate, PlatformEventDispatcher dispatcher) {
        this.delegate = Objects.requireNonNull(delegate, "ApplicationEventPublisher must not be null");
        this.dispatcher = dispatcher;
    }

    @Override
    public void publish(Object event) {
        if (event instanceof BaseEvent baseEvent) {
            dispatcher.publish(baseEvent);
        } else {
            delegate.publishEvent(event);
        }
    }
}

