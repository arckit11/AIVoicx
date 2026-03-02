package com.vnova.core.events;

import com.vnova.core.memory.event.MemoryOperationEvent;
import com.vnova.core.memory.event.MemoryOperationOutcome;
import com.vnova.observability.event.BaseEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Logging-based event publisher — logs events asynchronously in structured
 * JSON format.
 *
 * <p>
 * This is the initial implementation. Replace with Kafka/RabbitMQ when
 * a message broker is introduced — the {@link EventPublisher} contract
 * remains identical.
 */
@Component
public class LoggingEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

    @Async
    @Override
    public void publish(BaseEvent event) {
        if (event instanceof SessionExpiredEvent se) {
            log.info("[EVENT] {{\"eventType\":\"{}\", \"eventId\":\"{}\", \"source\":\"{}\", "
                    + "\"timestamp\":\"{}\", \"sessionId\":\"{}\", \"tenantId\":\"{}\", "
                    + "\"correlationId\":\"{}\"}}",
                    se.getEventType(), se.getEventId(), se.getSource(),
                    se.getTimestamp(), se.getSessionId(), se.getTenantId(),
                    se.getCorrelationId());
        } else if (event instanceof MemoryOperationEvent me) {
            if (me.getOutcome() == MemoryOperationOutcome.FAILURE) {
                log.warn("[MEMORY] {{\"eventType\":\"{}\", \"eventId\":\"{}\", \"source\":\"{}\", "
                        + "\"timestamp\":\"{}\", \"operation\":\"{}\", \"outcome\":\"{}\", "
                        + "\"tenantId\":\"{}\", \"sessionId\":\"{}\", \"correlationId\":\"{}\", "
                        + "\"contextEntries\":{}, \"errorType\":\"{}\", \"errorMessage\":\"{}\"}}",
                        me.getEventType(), me.getEventId(), me.getSource(),
                        me.getTimestamp(), me.getOperation(), me.getOutcome(),
                        me.getTenantId(), me.getSessionId(), me.getCorrelationId(),
                        me.getContextEntries(), me.getErrorType(), me.getErrorMessage());
            } else {
                log.info("[MEMORY] {{\"eventType\":\"{}\", \"eventId\":\"{}\", \"source\":\"{}\", "
                        + "\"timestamp\":\"{}\", \"operation\":\"{}\", \"outcome\":\"{}\", "
                        + "\"tenantId\":\"{}\", \"sessionId\":\"{}\", \"correlationId\":\"{}\", "
                        + "\"contextEntries\":{}}}",
                        me.getEventType(), me.getEventId(), me.getSource(),
                        me.getTimestamp(), me.getOperation(), me.getOutcome(),
                        me.getTenantId(), me.getSessionId(), me.getCorrelationId(),
                        me.getContextEntries());
            }
        } else if (event instanceof TenantAccessViolationEvent tv) {
            log.warn("[AUDIT] {{\"eventType\":\"{}\", \"eventId\":\"{}\", \"source\":\"{}\", "
                    + "\"timestamp\":\"{}\", \"entityId\":\"{}\", \"requestedTenantId\":\"{}\", "
                    + "\"actualTenantId\":\"{}\", \"tenantId\":\"{}\", \"correlationId\":\"{}\"}}",
                    tv.getEventType(), tv.getEventId(), tv.getSource(),
                    tv.getTimestamp(), tv.getEntityId(), tv.getRequestedTenantId(),
                    tv.getActualTenantId(), tv.getTenantId(), tv.getCorrelationId());
        } else {
            log.info("[EVENT] {{\"eventType\":\"{}\", \"eventId\":\"{}\", \"source\":\"{}\", "
                    + "\"timestamp\":\"{}\"}}",
                    event.getEventType(), event.getEventId(),
                    event.getSource(), event.getTimestamp());
        }
    }
}
