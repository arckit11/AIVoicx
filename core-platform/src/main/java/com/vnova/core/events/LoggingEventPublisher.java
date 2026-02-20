package com.vnova.core.events;

import com.vnova.observability.event.BaseEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Logging-based event publisher — logs events asynchronously.
 * Replace with Kafka/RabbitMQ in production.
 */
@Component
public class LoggingEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

    @Async
    @Override
    public void publish(BaseEvent event) {
        log.info("[EVENT] type={} id={} source={} timestamp={}",
                event.getEventType(), event.getEventId(),
                event.getSource(), event.getTimestamp());
    }
}
