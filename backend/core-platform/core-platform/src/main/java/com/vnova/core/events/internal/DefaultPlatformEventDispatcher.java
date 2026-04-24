package com.vnova.core.events.internal;

import com.vnova.core.authorization.ReactiveRequestContext;
import com.vnova.core.authorization.RequestContext;
import com.vnova.core.events.PlatformEventDispatcher;
import com.vnova.observability.event.BaseEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.function.Function;

@Component
public class DefaultPlatformEventDispatcher implements PlatformEventDispatcher {

    private static final Logger log = LoggerFactory.getLogger(DefaultPlatformEventDispatcher.class);
    private final ApplicationEventPublisher publisher;

    public DefaultPlatformEventDispatcher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public <T extends BaseEvent> Mono<Void> publish(Function<RequestContext, T> eventFactory) {
        return ReactiveRequestContext.get()
                .defaultIfEmpty(anonymousContext())
                .map(eventFactory)
                .doOnNext(this::publish)
                .then();
    }

    @Override
    public void publish(BaseEvent event) {
        if (event == null) return;

        log.debug("Dispatching event: {} [id={}, correlationId={}]", 
                event.getEventType(), event.getEventId(), event.getCorrelationId());
        
        // Spring's ApplicationEventPublisher handles the multicasting to sync/async listeners
        publisher.publishEvent(event);
    }

    private RequestContext anonymousContext() {
        return new RequestContext("anonymous", "system", Collections.emptyList(), "system-session", "system-correlation");
    }
}
