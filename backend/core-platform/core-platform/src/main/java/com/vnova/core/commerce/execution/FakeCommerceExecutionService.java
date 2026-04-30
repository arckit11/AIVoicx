package com.vnova.core.commerce.execution;

import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Development/testing fake implementation of ExecutionService.
 * Keeps tenantId and sessionId and returns a simulated response without calling tenants.
 */
@Service
@Primary
@Profile({"dev", "local", "test", "default"})
public class FakeCommerceExecutionService implements ExecutionService {

    @Override
    public Mono<Map<String, Object>> addToCart(String tenantId, String sessionId, Map<String, Object> payload) {
        return Mono.just(simulate("addToCart", tenantId, sessionId, payload));
    }

    @Override
    public Mono<Map<String, Object>> removeFromCart(String tenantId, String sessionId, Map<String, Object> payload) {
        return Mono.just(simulate("removeFromCart", tenantId, sessionId, payload));
    }

    @Override
    public Mono<Map<String, Object>> checkout(String tenantId, String sessionId, Map<String, Object> payload) {
        return Mono.just(simulate("checkout", tenantId, sessionId, payload));
    }

    private Map<String, Object> simulate(String action, String tenantId, String sessionId, Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        resp.put("action", action);
        resp.put("tenantId", tenantId);
        resp.put("sessionId", sessionId);
        resp.put("timestamp", Instant.now().toString());
        resp.put("status", "ok");
        resp.put("echo", payload == null ? Map.of() : payload);
        return resp;
    }

}
