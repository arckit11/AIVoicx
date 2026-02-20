package com.vnova.core.api;

import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.conversation.ConversationResponse;
import com.vnova.core.application.ConversationOrchestrator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/conversation")
public class ConversationController {

    private final ConversationOrchestrator orchestrator;

    public ConversationController(ConversationOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping
    public ResponseEntity<ConversationResponse> converse(@RequestBody ConversationRequest request) {
        ConversationResponse response = orchestrator.handle(request);
        return ResponseEntity.ok(response);
    }
}
