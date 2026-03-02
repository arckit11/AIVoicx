package com.vnova.ai.api;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.ai.llm.LlmAdapter;
import com.vnova.ai.planner.ActionPlanner;
import com.vnova.ai.reasoning.PromptBuilder;
import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.memory.MemorySnapshot;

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
    public ResponseEntity<AiResponse> reason(
            @RequestHeader(value = "X-Tenant-Id", required = true) String tenantId,
            @RequestHeader(value = "X-Session-Id", required = true) String sessionId,
            @RequestHeader(value = "Authorization", required = true) String authHeader,
            @RequestBody Map<String, Object> body) {

        // Validate authorization header (Bearer token format)
        if (!authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }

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
