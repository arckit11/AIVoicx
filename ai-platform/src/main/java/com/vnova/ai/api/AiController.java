package com.vnova.ai.api;

import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.ai.planner.ActionPlanner;
import com.vnova.ai.reasoning.PromptBuilder;
import com.vnova.ai.llm.LlmAdapter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final PromptBuilder promptBuilder;
    private final LlmAdapter llmAdapter;
    private final ActionPlanner actionPlanner;

    public AiController(PromptBuilder promptBuilder,
                         LlmAdapter llmAdapter,
                         ActionPlanner actionPlanner) {
        this.promptBuilder = promptBuilder;
        this.llmAdapter = llmAdapter;
        this.actionPlanner = actionPlanner;
    }

    @PostMapping("/reason")
    public ResponseEntity<AiResponse> reason(@RequestBody Map<String, Object> body) {
        // Extract request and memory from the body
        // In production, use proper deserialization
        String userMessage = (String) body.getOrDefault("userMessage", "");
        String prompt = promptBuilder.buildPrompt(userMessage, null);
        String rawResponse = llmAdapter.call(prompt);
        AiResponse response = actionPlanner.plan(rawResponse);
        return ResponseEntity.ok(response);
    }
}
