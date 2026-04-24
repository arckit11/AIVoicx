package com.vnova.core.events.persistence;

import com.vnova.core.logging.AuditEvent;
import com.vnova.core.logging.AuditEventRepository;
import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.MetadataMasker;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Listener that persisted events marked as persistent to the database.
 */
@Component
public class AuditEventListener {

    private static final Logger log = LoggerFactory.getLogger(AuditEventListener.class);
    private final AuditEventRepository repository;
    private final ObjectMapper objectMapper;

    public AuditEventListener(AuditEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    /**
     * Handles persistent events by mapping them to AuditEvent entities and saving to DB.
     * 
     * <p>This runs asynchronously due to the ApplicationEventMulticaster configuration.</p>
     */
    @Async("eventTaskExecutor")
    @EventListener
    public void handlePersistentEvent(BaseEvent event) {
        if (!event.isPersistent()) {
            return;
        }

        log.debug("[Audit] Persisting event: {}", event.getEventType());

        try {
            AuditEvent auditEntity = mapToEntity(event);
            // Fire and forget persistence since this is on a background thread already
            repository.save(auditEntity)
                    .doOnError(e -> log.error("[Audit] Failed to persist event {} [{}]: {}", 
                            event.getEventId(), event.getEventType(), e.getMessage()))
                    .subscribe();
        } catch (Exception e) {
            log.error("[Audit] Error mapping event {} to entity: {}", event.getEventId(), e.getMessage());
        }
    }

    private AuditEvent mapToEntity(BaseEvent event) throws Exception {
        Map<String, Object> maskedMetadata = MetadataMasker.mask(event.getMetadata());
        String metadataJson = objectMapper.writeValueAsString(maskedMetadata);

        return new AuditEvent(
                event.getCorrelationId(),
                event.getSessionId(),
                event.getTenantId(),
                "agent-v1",        // Placeholder: should ideally come from event or context
                "1.0.0",           // Placeholder
                event.getCategory(),
                event.getEventType(),
                "event-bus",       // Step name
                "COMPLETED",       // Status
                null,              // Input payload
                null,              // Output payload
                metadataJson
        );
    }
}
