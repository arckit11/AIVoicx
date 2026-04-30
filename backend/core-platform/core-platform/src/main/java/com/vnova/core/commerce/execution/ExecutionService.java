package com.vnova.core.commerce.execution;

import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Core-side interface for delegating tenant-specific actions to the execution layer.
 * Implementations must never make tenant calls directly from Core; they should delegate
 * to the execution layer or provide a fake implementation for tests.
 */
public interface ExecutionService {

    Mono<Map<String, Object>> addToCart(String tenantId, String sessionId, Map<String, Object> payload);

    Mono<Map<String, Object>> removeFromCart(String tenantId, String sessionId, Map<String, Object> payload);

    Mono<Map<String, Object>> checkout(String tenantId, String sessionId, Map<String, Object> payload);

}
