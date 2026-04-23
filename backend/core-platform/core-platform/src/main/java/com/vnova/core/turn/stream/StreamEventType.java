package com.vnova.core.turn.stream;

/**
 * Event type constants for Server-Sent Events streamed to turn update subscribers.
 */
public enum StreamEventType {
    /**
     * Turn has been accepted and queued; processing is starting.
     */
    TURN_PROCESSING,

    /**
     * LLM has generated a response and it is ready for delivery.
     */
    TURN_RESPONSE_READY,

    /**
     * Action requires confirmation or additional input from the user.
     */
    TURN_ACTION_REQUIRED,

    /**
     * Turn processing failed; no response available.
     */
    TURN_FAILED
}
