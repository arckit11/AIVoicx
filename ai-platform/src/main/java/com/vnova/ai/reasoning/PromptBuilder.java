package com.vnova.ai.reasoning;

import com.vnova.contracts.memory.MemorySnapshot;
import org.springframework.stereotype.Component;

/**
 * Builds the prompt string sent to the LLM.
 */
@Component
public class PromptBuilder {

    public String buildPrompt(String userMessage, MemorySnapshot memory) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an AI shopping assistant for vNova.\n\n");

        if (memory != null && !memory.recentTurns().isEmpty()) {
            sb.append("Conversation history:\n");
            for (var turn : memory.recentTurns()) {
                sb.append(turn.role()).append(": ").append(turn.content()).append("\n");
            }
            sb.append("\n");
        }

        sb.append("User: ").append(userMessage).append("\n");
        sb.append("\nRespond with a JSON object containing: message, actionType, actionPayload, suggestedFollowUps, confidence.\n");
        return sb.toString();
    }
}
