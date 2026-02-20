package com.vnova.ai.planner;

import com.vnova.contracts.conversation.AiResponse;
import org.springframework.stereotype.Component;

/**
 * Composes the final user-facing response from the AI reasoning result.
 */
@Component
public class ResponseComposer {

    public String compose(AiResponse aiResponse) {
        // Add post-processing, tone adjustment, etc.
        return aiResponse.message();
    }
}
