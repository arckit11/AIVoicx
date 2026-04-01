package com.vnova.core.events.internal;

import java.util.Objects;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.vnova.core.events.EventPublisher;

/**
 * Production {@link EventPublisher} implementation backed by Spring's {@link ApplicationEventPublisher}.
 *
 * <p>Events are for observability/auditing only and must never drive execution.</p>
 */
@Component
public class SpringEventPublisher implements EventPublisher {

    private final ApplicationEventPublisher delegate;

    public SpringEventPublisher(ApplicationEventPublisher delegate) {
        this.delegate = Objects.requireNonNull(delegate, "ApplicationEventPublisher must not be null");
    }

    @Override
    public void publish(Object event) {
        delegate.publishEvent(event);
    }
}

