package com.vnova.observability.logging;

/**
 * MDC and structured-logging key constants shared across all modules.
 *
 * <p>
 * Using a single source of truth for key names prevents typo-driven
 * mismatches between filters, lifters, and log appender configurations.
 * </p>
 */
public final class LogConstants {

    private LogConstants() {
        // utility class
    }

    /** MDC key for the tenant identifier. */
    public static final String TENANT_ID = "tenantId";

    /** MDC key for the session identifier. */
    public static final String SESSION_ID = "sessionId";

    /** MDC key for the request correlation identifier. */
    public static final String REQUEST_ID = "requestId";

    /** MDC key for the LLM provider name (e.g. GEMINI, OPENAI). */
    public static final String LLM_PROVIDER = "llmProvider";

    /** MDC key for the prompt character count. */
    public static final String LLM_PROMPT_SIZE = "llmPromptSize";

    /** MDC key for the LLM call latency in milliseconds. */
    public static final String LLM_LATENCY_MS = "llmLatencyMs";
}
