package com.vnova.observability.event;

/**
 * Standardized namespaced event names for the VNova platform.
 * 
 * <p>Format: [category].[subcategory].[action]</p>
 */
public final class EventNaming {

    private EventNaming() {
        // utility class
    }

    // --- USER CATEGORY ---
    public static final String USER_TURN_REQUESTED = "user.turn.requested";
    public static final String USER_TURN_COMPLETED = "user.turn.completed";
    public static final String USER_TURN_FAILED = "user.turn.failed";
    public static final String USER_SESSION_EXPIRED = "user.session.expired";
    public static final String USER_INTERACTION_ACCEPTED = "user.interaction.accepted";

    // --- AGENT CATEGORY ---
    public static final String AGENT_LIFECYCLE_STARTED = "agent.lifecycle.started";
    public static final String AGENT_LIFECYCLE_COMPLETED = "agent.lifecycle.completed";
    public static final String AGENT_DECISION_MADE = "agent.decision.made";
    public static final String AGENT_ACTION_EXECUTED = "agent.action.executed";

    // --- SYSTEM CATEGORY ---
    public static final String SYSTEM_ERROR_LLM = "system.error.llm";
    public static final String SYSTEM_ERROR_STT = "system.error.stt";
    public static final String SYSTEM_ERROR_TTS = "system.error.tts";
    public static final String SYSTEM_SECURITY_VIOLATION = "system.security.violation";
    public static final String SYSTEM_RESOURCE_EXHAUSTED = "system.resource.exhausted";

    // --- CATEGORIES ---
    public static final String CATEGORY_USER = "user";
    public static final String CATEGORY_AGENT = "agent";
    public static final String CATEGORY_SYSTEM = "system";
}
