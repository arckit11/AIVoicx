package com.vnova.ai.api;

import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.ai.planner.ActionPlanner;
import com.vnova.ai.reasoning.PromptBuilder;
import com.vnova.ai.llm.LlmAdapter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final PromptBuilder promptBuilder;
    private final LlmAdapter llmAdapter;
    private final ActionPlanner actionPlanner;
    private final ObjectMapper objectMapper;

    public AiController(PromptBuilder promptBuilder,
            LlmAdapter llmAdapter,
            ActionPlanner actionPlanner,
            ObjectMapper objectMapper) {
        this.promptBuilder = promptBuilder;
        this.llmAdapter = llmAdapter;
        this.actionPlanner = actionPlanner;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/reason")
    public ResponseEntity<AiResponse> reason(@RequestBody Map<String, Object> body) {
        String userMessage = (String) body.getOrDefault("userMessage", "");

        MemorySnapshot memory = null;
        if (body.containsKey("memory")) {
            try {
                memory = objectMapper.convertValue(body.get("memory"), MemorySnapshot.class);
            } catch (Exception e) {
                // Log or handle deserialization error
            }
        }

        String prompt = promptBuilder.buildPrompt(userMessage, memory);
        String rawResponse = llmAdapter.call(prompt);
        AiResponse response = actionPlanner.plan(rawResponse);
        return ResponseEntity.ok(response);
    }
}
