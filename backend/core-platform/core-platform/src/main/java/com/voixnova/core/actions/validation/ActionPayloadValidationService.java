package com.voixnova.core.actions.validation;

import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.exception.InvalidParameterTypeException;
import com.voixnova.core.actions.exception.MissingParameterException;
import com.voixnova.core.actions.schema.ActionPayloadFieldDef;
import com.voixnova.core.actions.schema.ActionPayloadSchemaRegistry;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Validates that a payload contains all required parameters for a given
 * {@link ActionType}.
 *
 * <p>
 * Delegates to {@link ActionPayloadSchemaRegistry} to look up the required
 * fields, then checks whether every required field is present in the
 * supplied payload map. Throws {@link MissingParameterException} if any
 * fields are absent.
 * </p>
 */
@Service
public class ActionPayloadValidationService {

    private final ActionPayloadSchemaRegistry schemaRegistry;

    public ActionPayloadValidationService(ActionPayloadSchemaRegistry schemaRegistry) {
        this.schemaRegistry = schemaRegistry;
    }

    /**
     * Validates that the given payload contains all required fields for the
     * specified action type.
     *
     * @param action  the action type whose schema to validate against
     * @param payload the key-value payload to check
     * @throws MissingParameterException if one or more required fields are
     *                                   missing from the payload
     */
    public void validatePayload(ActionType action, Map<String, Object> payload) {
        Map<String, Object> safePayload = payload == null ? Collections.emptyMap() : payload;
        List<ActionPayloadFieldDef> requiredFields = schemaRegistry.getFieldDefinitions(action);

        List<String> missingFields = requiredFields.stream()
                .map(ActionPayloadFieldDef::fieldName)
                .filter(field -> !safePayload.containsKey(field) || safePayload.get(field) == null)
                .collect(Collectors.toList());

        if (!missingFields.isEmpty()) {
            throw new MissingParameterException(missingFields);
        }

        for (ActionPayloadFieldDef field : requiredFields) {
            Object value = safePayload.get(field.fieldName());
            if (!field.expectedType().isInstance(value)) {
                throw new InvalidParameterTypeException(
                        field.fieldName(),
                        field.expectedType().getSimpleName(),
                        value.getClass().getSimpleName());
            }
        }
    }
}
