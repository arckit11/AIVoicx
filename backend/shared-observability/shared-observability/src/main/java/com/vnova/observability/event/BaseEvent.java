package com.vnova.observability.event;

import java.time.Instant;
import java.util.Collections;
import java.util.Map;

/**
 * Base class for all domain events in the VNova platform.
 *
 * <p>
 * Every event carries a unique ID, correlation context, and a timestamp.
 * Subclasses define their own {@link #getEventType()} to classify
 * the event for routing, logging, and metrics.
 * </p>
 */
public abstract class BaseEvent {

    private final String eventId;
    private final String correlationId;
    private final String sessionId;
    private final String tenantId;
    private final String source;
    private final Instant timestamp;
    private final String version;
    private final Map<String, Object> metadata;

    protected BaseEvent(String source,
                        String correlationId,
                        String sessionId,
                        String tenantId,
                        EventIdGenerator idGenerator,
                        EventTimeProvider timeProvider) {
        this(source, correlationId, sessionId, tenantId, "1", Collections.emptyMap(), idGenerator, timeProvider);
    }

    protected BaseEvent(String source,
                        String correlationId,
                        String sessionId,
                        String tenantId,
                        String version,
                        Map<String, Object> metadata,
                        EventIdGenerator idGenerator,
                        EventTimeProvider timeProvider) {
        this.eventId = idGenerator.generate();
        this.source = source;
        this.correlationId = correlationId;
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.version = version != null ? version : "1";
        this.metadata = metadata != null ? Map.copyOf(metadata) : Collections.emptyMap();
        this.timestamp = timeProvider.now();
    }

    /**
     * Returns a namespaced string that classifies this event (e.g. "user.turn.requested").
     */
    public abstract String getEventType();

    /**
     * Returns the category of the event (e.g. "user", "agent", "system").
     */
    public abstract String getCategory();

    /**
     * If true, this event will be persisted to the audit trail.
     */
    public boolean isPersistent() {
        return false;
    }

    /**
     * If true, this event must be processed synchronously.
     */
    public boolean isSynchronous() {
        return false;
    }

    public String getEventId() {
        return eventId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getSource() {
        return source;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getVersion() {
        return version;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{" +
                "eventId='" + eventId + '\'' +
                ", eventType='" + getEventType() + '\'' +
                ", correlationId='" + correlationId + '\'' +
                ", sessionId='" + sessionId + '\'' +
                ", tenantId='" + tenantId + '\'' +
                ", source='" + source + '\'' +
                ", version='" + version + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}
