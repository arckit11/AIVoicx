package com.vnova.ai.planner;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.conversation.AiResponse;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * Plans actions based on the raw LLM output.
 */
@Component
public class ActionPlanner {

    private static final Logger log = LoggerFactory.getLogger(ActionPlanner.class);
    private final ObjectMapper objectMapper;

    public ActionPlanner(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public AiResponse plan(String rawLlmOutput) {
        try {
            // Clean up backticks if present
            String cleanedOutput = rawLlmOutput.replaceAll("^```json\\s*", "").replaceAll("\\s*```$", "").trim();
            JsonNode root = objectMapper.readTree(cleanedOutput);

            String message = root.has("message") ? root.get("message").asText() : "";
            ActionType actionType = ActionType.UNKNOWN;
            if (root.has("actionType")) {
                try {
                    actionType = ActionType.valueOf(root.get("actionType").asText());
                } catch (IllegalArgumentException e) {
                    log.warn("Unknown action type: {}", root.get("actionType").asText());
                }
            }

            Map<String, Object> actionPayload = parseMap(root, "actionPayload");
            Map<String, Object> contextUpdates = parseMap(root, "contextUpdates");
            Map<String, Object> userContextUpdates = parseMap(root, "userContextUpdates");

            // TODO: Parse suggestedFollowUps and confidence properly

            return new AiResponse(
                    message.isEmpty() ? cleanedOutput : message,
                    actionType,
                    actionPayload,
                    contextUpdates,
                    userContextUpdates,
                    List.of(),
                    0.5);

        } catch (JsonProcessingException e) {
            log.error("Failed to parse LLM output: {}", rawLlmOutput, e);
            // Fallback for non-JSON responses
            return new AiResponse(
                    rawLlmOutput,
                    ActionType.UNKNOWN,
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    List.of(),
                    0.5);
        }
    }

    private Map<String, Object> parseMap(JsonNode root, String fieldName) {
        if (root.has(fieldName) && root.get(fieldName).isObject()) {
            return objectMapper.convertValue(root.get(fieldName), Map.class);
        }
        return Map.of();
    }
}
