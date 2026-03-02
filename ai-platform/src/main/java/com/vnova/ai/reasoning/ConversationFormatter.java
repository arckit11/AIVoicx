package com.vnova.ai.reasoning;

import com.vnova.contracts.memory.MemorySnapshot;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * Formats conversation history into a string suitable for LLM context.
 */
@Component
public class ConversationFormatter {

    public String format(MemorySnapshot memory) {
        if (memory == null || memory.recentTurns().isEmpty()) {
            return "";
        }

        return memory.recentTurns().stream()
                .map(t -> {
                    if ("summary".equals(t.type())) {
                        return t.role() + " [summary]: " + t.content();
                    } else {
                        return t.role() + ": " + t.content();
                    }
                })
                .collect(Collectors.joining("\n"));
    }
}
