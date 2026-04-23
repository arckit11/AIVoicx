package com.vnova.core.turn.logging;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.MDC;

import com.vnova.observability.logging.LogConstants;

/**
 * Utility for structured logging across the turn lifecycle.
 *
 * <p>Manages MDC (Mapped Diagnostic Context) setup and tear-down, and provides
 * convenience methods for logging events at each stage of turn processing.
 * All logging is production-grade: no sensitive user data, includes request IDs,
 * session IDs, tenant IDs, and latency measurements.</p>
 *
 * <p><strong>Usage Example:</strong></p>
 * <pre>
 * TurnLoggingContext ctx = TurnLoggingContext.create(turnId, sessionId, tenantId);
 * ctx.logTurnRequested(logger, correlationId);
 * ctx.logTurnQueued(logger);
 * ctx.markStageStart("PROCESSING");
 * // ... do work ...
 * ctx.logTurnCompleted(logger, intent, action);
 * ctx.cleanup();
 * </pre>
 */
public class TurnLoggingContext {

    private final UUID turnId;
    private final UUID sessionId;
    private final UUID tenantId;
    private final Instant createdAt;
    private Instant stageStartTime;
    private String currentStage;

    /**
     * Creates a new logging context for a turn.
     *
     * @param turnId the turn identifier
     * @param sessionId the session identifier
     * @param tenantId the tenant identifier (from TurnEntity)
     */
    private TurnLoggingContext(UUID turnId, UUID sessionId, UUID tenantId) {
        this.turnId = turnId;
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.createdAt = Instant.now();
        setupMDC();
    }

    /**
     * Factory method to create a logging context.
     *
     * @param turnId the turn identifier
     * @param sessionId the session identifier
     * @param tenantId the tenant identifier
     * @return a new TurnLoggingContext
     * @throws IllegalArgumentException if any parameter is null
     */
    public static TurnLoggingContext create(UUID turnId, UUID sessionId, UUID tenantId) {
        if (turnId == null) {
            throw new IllegalArgumentException("turnId cannot be null");
        }
        if (sessionId == null) {
            throw new IllegalArgumentException("sessionId cannot be null");
        }
        if (tenantId == null) {
            throw new IllegalArgumentException("tenantId cannot be null");
        }
        return new TurnLoggingContext(turnId, sessionId, tenantId);
    }

    /**
     * Safe factory method that handles null values gracefully.
     * Creates a context with safe fallbacks if values are null.
     * <strong>GUARANTEED TO NEVER THROW</strong> - catches all exceptions and returns safe instance.
     *
     * @param turnId the turn identifier (use "unknown" if null)
     * @param sessionId the session identifier (use "unknown" if null)
     * @param tenantId the tenant identifier (use "unknown" if null)
     * @return a new TurnLoggingContext with fallback values, or a default safe instance if anything fails
     */
    public static TurnLoggingContext createWithFallbacks(UUID turnId, UUID sessionId, UUID tenantId) {
        try {
            UUID safeTurnId = turnId != null ? turnId : UUID.nameUUIDFromBytes("unknown-turn".getBytes());
            UUID safeSessionId = sessionId != null ? sessionId : UUID.nameUUIDFromBytes("unknown-session".getBytes());
            UUID safeTenantId = tenantId != null ? tenantId : UUID.nameUUIDFromBytes("unknown-tenant".getBytes());
            return new TurnLoggingContext(safeTurnId, safeSessionId, safeTenantId);
        } catch (Exception e) {
            // Final safety net: if anything fails, create instance with random UUIDs
            try {
                return new TurnLoggingContext(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    UUID.randomUUID()
                );
            } catch (Exception fallbackError) {
                // Absolute last resort - should never happen, but just in case
                System.err.println("CRITICAL: TurnLoggingContext.createWithFallbacks() failed completely: " + fallbackError.getMessage());
                // Return a minimal instance that won't crash anything
                return new TurnLoggingContext(
                    UUID.fromString("00000000-0000-0000-0000-000000000001"),
                    UUID.fromString("00000000-0000-0000-0000-000000000002"),
                    UUID.fromString("00000000-0000-0000-0000-000000000003")
                );
            }
        }
    }

    /**
     * Sets up MDC values for this turn.
     * Safe - never throws, uses fallback values if needed.
     */
    private void setupMDC() {
        try {
            MDC.put(LogConstants.TURN_ID, turnId != null ? turnId.toString() : "unknown");
            MDC.put(LogConstants.SESSION_ID, sessionId != null ? sessionId.toString() : "unknown");
            MDC.put(LogConstants.TENANT_ID, tenantId != null ? tenantId.toString() : "unknown");
        } catch (Exception e) {
            // Fail-safe: never let logging crash the system
            System.err.println("Failed to setup MDC for logging context: " + e.getMessage());
        }
    }

    /**
     * Marks the start of a processing stage.
     *
     * @param stageName the stage name (e.g., "TURN_PROCESSING", "LLM_CALL", "VALIDATION")
     */
    public void markStageStart(String stageName) {
        this.stageStartTime = Instant.now();
        this.currentStage = stageName;
        MDC.put(LogConstants.STAGE_NAME, stageName);
    }

    /**
     * Records the end of a stage and logs latency.
     *
     * @return the latency in milliseconds
     */
    public long getStageLatencyMs() {
        if (stageStartTime == null) {
            return 0;
        }
        long latency = Instant.now().toEpochMilli() - stageStartTime.toEpochMilli();
        MDC.put(LogConstants.LATENCY_MS, String.valueOf(latency));
        return latency;
    }

    /**
     * Gets the total elapsed time since this context was created.
     *
     * @return the total elapsed time in milliseconds
     */
    public long getTotalLatencyMs() {
        return Instant.now().toEpochMilli() - createdAt.toEpochMilli();
    }

    /**
     * Logs TURN_REQUESTED stage.
     *
     * @param logger the logger
     * @param correlationId the correlation ID (may be null)
     * @param inputType the input type (e.g., "VOICE", "TEXT")
     */
    public void logTurnRequested(Logger logger, UUID correlationId, String inputType) {
        MDC.put(LogConstants.STAGE_NAME, "TURN_REQUESTED");
        if (correlationId != null) {
            MDC.put(LogConstants.REQUEST_ID, correlationId.toString());
        }
        logger.info(
                "Turn requested | turn_id={} | session_id={} | tenant_id={} | input_type={} | correlation_id={}",
                turnId, sessionId, tenantId, inputType, correlationId != null ? correlationId : "none");
    }

    /**
     * Logs TURN_QUEUED stage.
     *
     * @param logger the logger
     */
    public void logTurnQueued(Logger logger) {
        MDC.put(LogConstants.STAGE_NAME, "TURN_QUEUED");
        long elapsedMs = getTotalLatencyMs();
        MDC.put(LogConstants.LATENCY_MS, String.valueOf(elapsedMs));
        logger.info(
                "Turn queued for async processing | turn_id={} | session_id={} | tenant_id={} | total_latency_ms={}",
                turnId, sessionId, tenantId, elapsedMs);
    }

    /**
     * Logs TURN_PROCESSING stage start.
     *
     * @param logger the logger
     */
    public void logTurnProcessingStart(Logger logger) {
        markStageStart("TURN_PROCESSING");
        logger.info(
                "Turn processing started | turn_id={} | session_id={} | tenant_id={}",
                turnId, sessionId, tenantId);
    }

    /**
     * Logs intermediate processing stage (e.g., LLM call).
     *
     * @param logger the logger
     * @param stageName the stage name
     */
    public void logProcessingStage(Logger logger, String stageName) {
        markStageStart(stageName);
        logger.debug(
                "Processing stage started | turn_id={} | session_id={} | stage={}",
                turnId, sessionId, stageName);
    }

    /**
     * Logs TURN_COMPLETED stage with intent and action.
     *
     * @param logger the logger
     * @param intent the detected intent (non-null)
     * @param action the validated action (non-null)
     * @param confidence the confidence score (optional)
     */
    public void logTurnCompleted(Logger logger, String intent, String action, Double confidence) {
        MDC.put(LogConstants.STAGE_NAME, "TURN_COMPLETED");
        long stageLat = getStageLatencyMs();
        long totalLat = getTotalLatencyMs();
        logger.info(
                "Turn completed successfully | turn_id={} | session_id={} | tenant_id={} | "
                        + "intent={} | action={} | confidence={} | stage_latency_ms={} | total_latency_ms={}",
                turnId, sessionId, tenantId, intent, action, confidence, stageLat, totalLat);
    }

    /**
     * Logs TURN_FAILED stage with failure details.
     *
     * @param logger the logger
     * @param failureReason the reason for failure (non-null)
     * @param errorMessage the error details (optional)
     * @param retryCount the retry attempt count (for transient failures)
     */
    public void logTurnFailed(Logger logger, String failureReason, String errorMessage, int retryCount) {
        MDC.put(LogConstants.STAGE_NAME, "TURN_FAILED");
        MDC.put(LogConstants.FAILURE_REASON, failureReason);
        if (errorMessage != null && !errorMessage.isBlank()) {
            MDC.put(LogConstants.ERROR_MESSAGE, errorMessage);
        }
        if (retryCount > 0) {
            MDC.put(LogConstants.RETRY_COUNT, String.valueOf(retryCount));
        }
        long totalLat = getTotalLatencyMs();
        MDC.put(LogConstants.LATENCY_MS, String.valueOf(totalLat));

        logger.error(
                "Turn failed | turn_id={} | session_id={} | tenant_id={} | "
                        + "failure_reason={} | error_message={} | retry_count={} | total_latency_ms={}",
                turnId, sessionId, tenantId, failureReason, errorMessage, retryCount, totalLat);
    }

    /**
     * Logs a retry attempt during processing.
     *
     * @param logger the logger
     * @param retryCount the current retry count (1-based)
     * @param maxRetries the maximum number of retries allowed
     * @param reason the reason for the retry
     */
    public void logRetryAttempt(Logger logger, int retryCount, int maxRetries, String reason) {
        MDC.put(LogConstants.RETRY_COUNT, String.valueOf(retryCount));
        logger.warn(
                "Retry attempt | turn_id={} | session_id={} | tenant_id={} | "
                        + "retry={}/{} | reason={}",
                turnId, sessionId, tenantId, retryCount, maxRetries, reason);
    }

    /**
     * Clears MDC entries for this turn.
     */
    public void cleanup() {
        MDC.remove(LogConstants.TURN_ID);
        MDC.remove(LogConstants.SESSION_ID);
        MDC.remove(LogConstants.TENANT_ID);
        MDC.remove(LogConstants.STAGE_NAME);
        MDC.remove(LogConstants.LATENCY_MS);
        MDC.remove(LogConstants.REQUEST_ID);
        MDC.remove(LogConstants.FAILURE_REASON);
        MDC.remove(LogConstants.ERROR_MESSAGE);
        MDC.remove(LogConstants.RETRY_COUNT);
    }
}
