package com.vnova.ai.event;

import com.vnova.ai.error.LLMErrorType;
import java.time.Instant;

/**
 * Structured, immutable event emitted when an LLM provider integration fails.
 *
 * <p>
 * This event acts as the integration boundary for observability pipelines.
 * It is strictly structurally isolated from the raw context payloads,
 * explicitly enforcing data privacy by mapping only operational metadata.
 * </p>
 *
 * @param tenantId      The exact identifier of the tenant executing the trace.
 * @param sessionId     The identifier of the active user session.
 * @param provider      The generic literal name of the LLM provider (e.g.,
 *                      "openai", "gemini").
 * @param model         The discrete model mapping identifier (e.g., "gpt-4o").
 * @param errorType     The universally standardized taxonomy error enumeration.
 * @param errorMessage  The sanitized context describing the failure boundary.
 * @param timestamp     The exact system instant the fault was captured.
 * @param correlationId The request correlation ID aligning with distributed
 *                      tracing paths.
 *
 * @since 1.0.0
 */
public final class LLMErrorEvent {

    private final String tenantId;
    private final String sessionId;
    private final String provider;
    private final String model;
    private final LLMErrorType errorType;
    private final String errorMessage;
    private final Instant timestamp;
    private final String correlationId;

    /**
     * Constructor enforcing basic non-nullability where logically
     * applicable for event pipelines.
     */
    public LLMErrorEvent(
            String tenantId,
            String sessionId,
            String provider,
            String model,
            LLMErrorType errorType,
            String errorMessage,
            Instant timestamp,
            String correlationId) {
        if (provider == null || provider.isBlank())
            throw new IllegalArgumentException("provider must not be blank");
        if (model == null || model.isBlank())
            throw new IllegalArgumentException("model must not be blank");
        if (errorType == null)
            throw new IllegalArgumentException("errorType must not be null");
        if (timestamp == null)
            timestamp = Instant.now();

        this.tenantId = tenantId;
        this.sessionId = sessionId;
        this.provider = provider;
        this.model = model;
        this.errorType = errorType;
        this.errorMessage = errorMessage;
        this.timestamp = timestamp;
        this.correlationId = correlationId;
    }

    public String tenantId() {
        return tenantId;
    }

    public String sessionId() {
        return sessionId;
    }

    public String provider() {
        return provider;
    }

    public String model() {
        return model;
    }

    public LLMErrorType errorType() {
        return errorType;
    }

    public String errorMessage() {
        return errorMessage;
    }

    public Instant timestamp() {
        return timestamp;
    }

    public String correlationId() {
        return correlationId;
    }

    /**
     * Identifiable event type string bridging payload integrations across global
     * event buses.
     */
    public String getEventType() {
        return "LLM_ERROR_EVENT";
    }
}
