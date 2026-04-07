package com.vnova.execution.action;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

/**
 * Custom JSON deserializer for ActionType enum.
 * 
 * Converts JSON action string to ActionType enum with validation.
 * Invalid action strings throw JsonMappingException during deserialization.
 * 
 * ✓ FAIL-FAST: Invalid actions rejected at deserialization boundary
 * ✓ TYPE-SAFE: Ensures only valid ActionType values exist
 * ✓ CLIENT FEEDBACK: Error messages indicate valid actions
 * 
 * SECURITY BENEFIT:
 * - Prevents null/invalid actions from reaching business logic
 * - Whitelist-based validation (enum values are the whitelist)
 * - No additional validation layer needed later
 */
public class ActionTypeDeserializer extends JsonDeserializer<ActionType> {

    @Override
    public ActionType deserialize(JsonParser jp, DeserializationContext ctxt) throws IOException {
        String actionStr = jp.getValueAsString();
        
        if (actionStr == null) {
            throw new IllegalArgumentException("Action must not be null. Supported actions: SEARCH_PRODUCTS, ADD_TO_CART, REMOVE_FROM_CART, CHECKOUT");
        }
        
        ActionType actionType = ActionType.fromString(actionStr);
        if (actionType == null) {
            throw new IllegalArgumentException(
                "Invalid action '" + actionStr + "'. Supported actions: SEARCH_PRODUCTS, ADD_TO_CART, REMOVE_FROM_CART, CHECKOUT"
            );
        }
        
        return actionType;
    }

}
