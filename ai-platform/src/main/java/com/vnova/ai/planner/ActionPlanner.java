package com.vnova.ai.planner;

import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.conversation.AiResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Plans actions based on the raw LLM output.
 */
@Component
public class ActionPlanner {

    public AiResponse plan(String rawLlmOutput) {
        // TODO: Parse structured JSON from LLM output
        // For now, return a basic response
        return new AiResponse(
                rawLlmOutput,
                ActionType.UNKNOWN,
                Map.of(),
                Map.of(),
                List.of(),
                0.5);
    }
}
