package com.vnova.ai.reasoning;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.contracts.memory.SessionContext;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Builds the prompt string sent to the LLM.
 * Includes session context and conversation history.
 */
@Component
public class PromptBuilder {

    private final ConversationFormatter conversationFormatter;

    public PromptBuilder(ConversationFormatter conversationFormatter) {
        this.conversationFormatter = conversationFormatter;
    }

    public String buildPrompt(String userMessage, MemorySnapshot memory) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an AI shopping assistant for vNova.\n\n");

        // Inject session context
        if (memory != null && memory.sessionContext() != null) {
            sb.append(formatSessionContext(memory.sessionContext()));
        }

        // Inject long-term user context
        if (memory != null && memory.userMetadata() != null && !memory.userMetadata().isEmpty()) {
            sb.append(formatUserContext(memory.userMetadata()));
        }

        // Inject active context from execution results
        if (memory != null && memory.contextMetadata() != null && !memory.contextMetadata().isEmpty()) {
            sb.append(formatActiveContext(memory.contextMetadata()));
        }

        if (memory != null && !memory.recentTurns().isEmpty()) {
            sb.append("Use the conversation history below to maintain context and avoid repeating information.\n");
            sb.append("Conversation history:\n");
            sb.append(conversationFormatter.format(memory));
            sb.append("\n\n");
        }

        sb.append("User: ").append(userMessage).append("\n");
        sb.append("\nINSTRUCTIONS:\n");
        sb.append(
                "1. Respond with a JSON object containing: message, actionType, actionPayload, suggestedFollowUps, confidence, userContextUpdates.\n");
        sb.append(
                "2. If the user states a preference, dietary restriction, or fact about themselves (e.g., 'I am vegan', 'My favorite brand is Nike'), ");
        sb.append(
                "extract it and include it in the `userContextUpdates` map. Use simple key-value pairs (e.g., \"diet\": \"vegan\").\n");
        return sb.toString();
    }

    private String formatSessionContext(SessionContext ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("Session context:\n");
        sb.append("- Session ID: ").append(ctx.sessionId()).append("\n");

        if (ctx.tenantId() != null) {
            sb.append("- Tenant: ").append(ctx.tenantId()).append("\n");
        }
        if (ctx.userId() != null) {
            sb.append("- User: ").append(ctx.userId()).append("\n");
        }

        sb.append("- Turn count: ").append(ctx.turnCount()).append("\n");

        if (ctx.sessionStartedAt() != null) {
            Duration elapsed = Duration.between(ctx.sessionStartedAt(), Instant.now());
            sb.append("- Session age: ").append(formatDuration(elapsed)).append("\n");
        }

        sb.append("\n");
        return sb.toString();
    }

    private String formatDuration(Duration d) {
        long hours = d.toHours();
        long minutes = d.toMinutesPart();
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        if (minutes > 0) {
            return minutes + "m";
        }
        return "just started";
    }

    private String formatActiveContext(Map<String, Object> contextMetadata) {
        StringBuilder sb = new StringBuilder();
        sb.append("Active context:\n");
        for (var entry : contextMetadata.entrySet()) {
            sb.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        sb.append("\n");
        return sb.toString();
    }

    private String formatUserContext(Map<String, Object> userMetadata) {
        StringBuilder sb = new StringBuilder();
        sb.append("Long-term user preferences & history:\n");
        for (var entry : userMetadata.entrySet()) {
            sb.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        sb.append("\n");
        return sb.toString();
    }
}
