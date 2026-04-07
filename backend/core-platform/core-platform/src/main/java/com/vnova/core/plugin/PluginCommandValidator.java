package com.vnova.core.plugin;

import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.execution.plugin.PluginResponseBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Validates a {@link PluginCommand} against the Plugin Command Contract.
 *
 * <p>Validation rules:</p>
 * <ul>
 *   <li>{@code action} must be non-null (enum membership is guaranteed by the type system)</li>
 *   <li>{@code correlationId} must be non-null and non-blank</li>
 *   <li>{@code timestamp} must be non-null</li>
 *   <li>{@code tenantId} must be non-null and non-blank</li>
 *   <li>{@code payload} must be non-null</li>
 * </ul>
 *
 * <p>Returns an empty {@link Optional} when valid, or a {@code FAILURE}
 * {@link PluginResponse} describing the first violated rule.</p>
 */
@Service
public class PluginCommandValidator {

    private static final Logger log = LoggerFactory.getLogger(PluginCommandValidator.class);
    
    private final PluginResponseBuilder responseBuilder;

    public PluginCommandValidator(PluginResponseBuilder responseBuilder) {
        this.responseBuilder = responseBuilder;
    }

    /**
     * Validates the given command.
     *
     * @param command the command to validate
     * @return empty if valid; otherwise a FAILURE response with error details
     */
    public Optional<PluginResponse> validate(PluginCommand command) {
        if (command == null) {
            log.error("[correlationId=UNKNOWN] PluginCommand is null");
            return Optional.of(failureResponse(null, "VALIDATION_ERROR", "PluginCommand must not be null"));
        }

        String cid = command.correlationId();

        if (command.action() == null) {
            log.error("[correlationId={}] Validation failed: action is null", cid);
            return Optional.of(failureResponse(command, "VALIDATION_ERROR", "action must not be null"));
        }

        if (isBlank(command.correlationId())) {
            log.error("[correlationId=null] Validation failed: correlationId is blank");
            return Optional.of(failureResponse(command, "VALIDATION_ERROR", "correlationId is required"));
        }

        if (command.timestamp() == null) {
            log.error("[correlationId={}] Validation failed: timestamp is null", cid);
            return Optional.of(failureResponse(command, "VALIDATION_ERROR", "timestamp is required"));
        }

        if (isBlank(command.tenantId())) {
            log.error("[correlationId={}] Validation failed: tenantId is blank", cid);
            return Optional.of(failureResponse(command, "VALIDATION_ERROR", "tenantId is required"));
        }

        if (command.payload() == null) {
            log.error("[correlationId={}] Validation failed: payload is null", cid);
            return Optional.of(failureResponse(command, "VALIDATION_ERROR", "payload must not be null"));
        }

        log.debug("[correlationId={}] Command validation passed", cid);
        return Optional.empty();
    }

    // ── Internal ─────────────────────────────────────────────────────

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private PluginResponse failureResponse(PluginCommand command, String errorCode, String errorMessage) {
        return responseBuilder.buildFailure(command, errorCode, errorMessage);
    }
}
