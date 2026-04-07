package com.vnova.core.plugin;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.execution.plugin.PluginResponseBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Validates a {@link PluginCommand}'s payload against the schema defined
 * in {@link PluginCommandSchemaRegistry}.
 *
 * <p>For each required field the validator checks:</p>
 * <ol>
 *   <li>The field exists in the payload (is present and non-null)</li>
 *   <li>The field value is assignable to the expected Java type</li>
 * </ol>
 *
 * <p>Returns {@link Optional#empty()} when valid, or a structured
 * {@code FAILURE} response on the first violated rule.</p>
 */
@Service
public class CommandSchemaValidator {

    private static final Logger log = LoggerFactory.getLogger(CommandSchemaValidator.class);

    private final PluginCommandSchemaRegistry registry;
    private final PluginResponseBuilder responseBuilder;

    public CommandSchemaValidator(PluginCommandSchemaRegistry registry, PluginResponseBuilder responseBuilder) {
        this.registry = registry;
        this.responseBuilder = responseBuilder;
    }

    /**
     * Validates the payload of the given command against its action's schema.
     *
     * @param command a command that has already passed contract-level validation
     * @return empty if valid; otherwise a FAILURE response with error details
     */
    public Optional<PluginResponse> validate(PluginCommand command) {
        PluginAction action = command.action();
        String cid = command.correlationId();
        Map<String, Object> payload = command.payload();

        log.debug("[correlationId={}] Looking up schema for action={}", cid, action);

        List<PluginPayloadFieldDef> requiredFields = registry.getRequiredFields(action);

        if (requiredFields.isEmpty()) {
            log.debug("[correlationId={}] No schema registered for action={}, skipping payload validation",
                    cid, action);
            return Optional.empty();
        }

        for (PluginPayloadFieldDef field : requiredFields) {
            // 1. Presence check
            if (!payload.containsKey(field.fieldName()) || payload.get(field.fieldName()) == null) {
                String msg = "Missing required field '" + field.fieldName() + "' for action " + action;
                log.error("[correlationId={}] Schema validation failed: {}", cid, msg);
                return Optional.of(responseBuilder.buildFailure(command, "SCHEMA_VALIDATION_ERROR", msg));
            }

            // 2. Type check
            Object value = payload.get(field.fieldName());
            if (!field.expectedType().isInstance(value)) {
                String msg = "Field '" + field.fieldName() + "' must be of type "
                        + field.expectedType().getSimpleName()
                        + " but received " + value.getClass().getSimpleName()
                        + " for action " + action;
                log.error("[correlationId={}] Schema validation failed: {}", cid, msg);
                return Optional.of(responseBuilder.buildFailure(command, "SCHEMA_VALIDATION_ERROR", msg));
            }
        }

        log.info("[correlationId={}] Schema validation passed for action={}", cid, action);
        return Optional.empty();
    }
}
