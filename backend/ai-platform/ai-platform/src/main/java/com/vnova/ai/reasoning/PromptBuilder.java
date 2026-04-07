package com.vnova.ai.reasoning;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.contracts.memory.SessionContext;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Component
public class PromptBuilder {

    private final ConversationFormatter conversationFormatter;

    public PromptBuilder(ConversationFormatter conversationFormatter) {
        this.conversationFormatter = conversationFormatter;
    }

    public String buildPrompt(String userMessage, MemorySnapshot memory) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an AI shopping assistant for vNova.\n\n");

        // Security directive — payment data protection
        sb.append("SECURITY RULES:\n");
        sb.append("- You must NEVER ask for, accept, or process payment details such as ");
        sb.append("card numbers, CVV, OTP, PIN, or banking information.\n");
        sb.append("- If the user attempts to provide payment details, respond with: ");
        sb.append("\"For your security, payment details cannot be provided by voice. ");
        sb.append("Please complete payment in the secure checkout screen.\"\n");
        sb.append("- When a user requests checkout (e.g., \"checkout my order\", \"place the order\"), ");
        sb.append("emit actionType INITIATE_CHECKOUT with no payment data.\n");
        sb.append("- NEVER include card numbers, CVV, OTP, PIN, or bank account numbers in your response.\n\n");

        if (memory != null && memory.sessionContext() != null) {
            sb.append(formatSessionContext(memory.sessionContext()));
        }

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
        sb.append("\nRespond with a JSON object containing: message, actionType, actionPayload, suggestedFollowUps, confidence.\n");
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

    private String formatDuration(Duration duration) {
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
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
        for (Map.Entry<String, Object> entry : contextMetadata.entrySet()) {
            sb.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        sb.append("\n");
        return sb.toString();
    }
}

