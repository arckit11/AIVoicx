package com.vnova.execution.plugin.model;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

/**
 * Custom JSON deserializer for ActionType enum.
 *
 * Converts JSON action string to ActionType enum with validation.
 *
 * ✓ TYPE-SAFE: Ensures only valid ActionType values exist
 */
public class ActionTypeDeserializer extends JsonDeserializer<ActionType> {

    @Override
    public ActionType deserialize(JsonParser jp, DeserializationContext ctxt) throws IOException {
        String actionStr = jp.getText();
        ActionType actionType = ActionType.fromString(actionStr);
        if (actionType == null) {
            throw new IllegalArgumentException("Invalid action: " + actionStr);
        }
        return actionType;
    }
}
