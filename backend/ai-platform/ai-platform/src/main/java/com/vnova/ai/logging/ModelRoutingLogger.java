package com.vnova.ai.logging;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;

public class ModelRoutingLogger {

    public void logRequest(LlmRequest request) {
        System.out.println("[LOGGER] Request: tenant=" + request.tenantId() +
                           ", session=" + request.sessionId() +
                           ", requestId=" + request.requestId() +
                           ", model=" + request.model() +
                           ", prompt=" + request.prompt());
    }

    public void logResponse(LlmRequest request, LlmResponse response) {
        System.out.println("[LOGGER] Response for requestId=" + request.requestId() +
                           ": " + response.responseText());
    }
}