package com.vnova.observability.event;

/**
 * Event emitted when a new conversation is started.
 */
public class ConversationStartedEvent extends BaseEvent {

    private final String sessionId;
    private final String tenantId;

    public ConversationStartedEvent(String sessionId, String tenantId) {
        super("core-platform");
        this.sessionId = sessionId;
        this.tenantId = tenantId;
    }

    @Override
    public String getEventType() {
        return "CONVERSATION_STARTED";
    }

    public String getSessionId() { return sessionId; }
    public String getTenantId() { return tenantId; }
}
